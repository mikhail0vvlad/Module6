package com.example.nobelserver.routing

import com.example.nobelserver.di.AppModule
import com.example.nobelserver.domain.dto.ErrorResponse
import com.example.nobelserver.domain.dto.LoginRequest
import com.example.nobelserver.domain.dto.LoginResponse
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.authRoutes(module: AppModule) {
    route("/auth") {
        post("/login") {
            val body = try {
                call.receive<LoginRequest>()
            } catch (_: Throwable) {
                call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid body"))
                return@post
            }
            val user = module.authenticate(body.username, body.password)
            if (user == null) {
                call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Invalid credentials"))
                return@post
            }
            val token = module.jwt.generate(user.username, user.role)
            call.respond(LoginResponse(token.token, token.expiresAtEpochMs))
        }
    }
}
