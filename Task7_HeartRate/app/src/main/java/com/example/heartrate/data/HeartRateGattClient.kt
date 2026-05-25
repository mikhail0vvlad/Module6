package com.example.heartrate.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow

private const val TAG = "HeartRateGatt"
private const val CONNECT_TIMEOUT_MS = 10_000L

class HeartRateGattClient(private val context: Context) {

    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter = manager.adapter
    private val handler = Handler(Looper.getMainLooper())

    private val _connection = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connection: StateFlow<ConnectionState> = _connection.asStateFlow()

    private var gatt: BluetoothGatt? = null

    /** Очищает кэш GATT-сервисов Android — решает большинство ошибок «133» при повторных коннектах */
    @SuppressLint("MissingPermission")
    private fun refreshDeviceCache(g: BluetoothGatt): Boolean = try {
        val method = g.javaClass.getMethod("refresh")
        method.invoke(g) as? Boolean ?: false
    } catch (e: Exception) {
        Log.w(TAG, "refresh() недоступен: ${e.message}")
        false
    }

    @SuppressLint("MissingPermission")
    fun connectAndObserve(address: String): Flow<HeartRateGattProfile.Measurement> = callbackFlow {
        val device: BluetoothDevice = adapter.getRemoteDevice(address)
        _connection.value = ConnectionState.Connecting
        Log.d(TAG, "Подключение к $address (${device.name})")

        // Таймаут: если за 10 с не перешли в Connected — сообщаем об ошибке
        val timeoutRunnable = Runnable {
            if (_connection.value is ConnectionState.Connecting ||
                _connection.value is ConnectionState.DiscoveringServices
            ) {
                Log.e(TAG, "Таймаут подключения")
                _connection.value = ConnectionState.Error(
                    "Таймаут подключения (10 с). Убедитесь, что устройство рекламирует Heart Rate сервис в LightBlue."
                )
                close()
            }
        }
        handler.postDelayed(timeoutRunnable, CONNECT_TIMEOUT_MS)

        val callback = object : BluetoothGattCallback() {

            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                Log.d(TAG, "onConnectionStateChange: status=$status newState=$newState")
                when {
                    newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS -> {
                        Log.d(TAG, "STATE_CONNECTED → refreshCache + requestMtu")
                        refreshDeviceCache(g)
                        // requestMtu запускает внутренний exchange и стабилизирует стек до discoverServices
                        g.requestMtu(512)
                    }
                    newState == BluetoothProfile.STATE_DISCONNECTED -> {
                        handler.removeCallbacks(timeoutRunnable)
                        val msg = when (status) {
                            BluetoothGatt.GATT_SUCCESS -> "Устройство отключилось"
                            133 -> "Ошибка 133: устройство недоступно. Перезапустите Advertise в LightBlue и попробуйте снова."
                            8   -> "Ошибка 8: таймаут соединения. Поднесите телефон ближе."
                            else -> "Разрыв соединения (статус $status)"
                        }
                        Log.e(TAG, msg)
                        _connection.value = if (status == BluetoothGatt.GATT_SUCCESS)
                            ConnectionState.Disconnected
                        else
                            ConnectionState.Error(msg)
                        close()
                    }
                }
            }

            override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                Log.d(TAG, "onMtuChanged mtu=$mtu status=$status → discoverServices")
                _connection.value = ConnectionState.DiscoveringServices
                // После MTU exchange небольшая пауза перед discovery
                handler.postDelayed({ g.discoverServices() }, 300)
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                Log.d(TAG, "onServicesDiscovered status=$status")
                handler.removeCallbacks(timeoutRunnable)

                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _connection.value = ConnectionState.Error("Не удалось получить сервисы (статус $status)")
                    close()
                    return
                }

                // Логируем все найденные сервисы для отладки
                g.services.forEach { svc ->
                    Log.d(TAG, "Сервис: ${svc.uuid}")
                    svc.characteristics.forEach { c -> Log.d(TAG, "  Характеристика: ${c.uuid}") }
                }

                val service = g.getService(HeartRateGattProfile.SERVICE_HEART_RATE)
                val char = service?.getCharacteristic(HeartRateGattProfile.CHAR_HEART_RATE_MEASUREMENT)
                if (char == null) {
                    _connection.value = ConnectionState.Error(
                        "Heart Rate сервис (0x180D) не найден. " +
                        "В LightBlue добавьте сервис Heart Rate и запустите Advertise."
                    )
                    close()
                    return
                }

                g.setCharacteristicNotification(char, true)
                val descriptor = char.getDescriptor(HeartRateGattProfile.DESC_CLIENT_CHARACTERISTIC_CONFIG)
                if (descriptor == null) {
                    _connection.value = ConnectionState.Error("CCC дескриптор (0x2902) отсутствует")
                    close()
                    return
                }

                handler.postDelayed({
                    Log.d(TAG, "Записываем CCC дескриптор → включаем уведомления")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        g.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        g.writeDescriptor(descriptor)
                    }
                    // Connected выставляем в onDescriptorWrite, когда уведомления реально включены
                }, 300)
            }

            override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    Log.d(TAG, "CCC дескриптор записан успешно → уведомления включены")
                    _connection.value = ConnectionState.Connected(device.name)
                } else {
                    Log.e(TAG, "Ошибка записи CCC дескриптора: статус $status")
                    _connection.value = ConnectionState.Error("Не удалось включить уведомления (статус $status)")
                    close()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
                @Suppress("DEPRECATION")
                handleMeasurement(c.uuid, c.value ?: return)
            }

            override fun onCharacteristicChanged(
                g: BluetoothGatt,
                c: BluetoothGattCharacteristic,
                value: ByteArray
            ) = handleMeasurement(c.uuid, value)

            private fun handleMeasurement(uuid: java.util.UUID, data: ByteArray) {
                if (uuid != HeartRateGattProfile.CHAR_HEART_RATE_MEASUREMENT) return
                Log.d(TAG, "HR данные: ${data.joinToString { "%02X".format(it) }}")
                HeartRateGattProfile.parseMeasurement(data)?.let { trySend(it) }
            }
        }

        gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)

        awaitClose {
            Log.d(TAG, "awaitClose → disconnect")
            handler.removeCallbacksAndMessages(null)
            runCatching { gatt?.disconnect() }
            runCatching { gatt?.close() }
            gatt = null
            _connection.value = ConnectionState.Disconnected
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        handler.removeCallbacksAndMessages(null)
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        _connection.value = ConnectionState.Disconnected
    }
}
