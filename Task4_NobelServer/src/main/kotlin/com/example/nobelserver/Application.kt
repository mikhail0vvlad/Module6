package com.example.nobelserver

import com.example.nobelserver.di.AppModule
import com.example.nobelserver.plugins.configureAuthentication
import com.example.nobelserver.plugins.configureCORS
import com.example.nobelserver.plugins.configureCallLogging
import com.example.nobelserver.plugins.configureContentNegotiation
import com.example.nobelserver.plugins.configureStatusPages
import com.example.nobelserver.routing.authRoutes
import com.example.nobelserver.routing.prizeRoutes
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun main(args: Array<String>) = io.ktor.server.netty.EngineMain.main(args)

fun Application.module() {
    val deps = AppModule(environment)
    configureContentNegotiation()
    configureCORS()
    configureCallLogging()
    configureStatusPages()
    configureAuthentication(deps.jwt)

    routing {
        get("/") { call.respondText("Nobel API · Module 6 · Task 4") }
        authRoutes(deps)
        prizeRoutes(deps)
    }
}
