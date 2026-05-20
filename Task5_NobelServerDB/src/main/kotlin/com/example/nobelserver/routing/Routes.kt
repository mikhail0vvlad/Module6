package com.example.nobelserver.routing

import com.example.nobelserver.di.AppModule
import com.example.nobelserver.domain.dto.ErrorResponse
import com.example.nobelserver.domain.dto.LoginRequest
import com.example.nobelserver.domain.dto.LoginResponse
import com.example.nobelserver.domain.dto.MessageResponse
import com.example.nobelserver.domain.model.UserProfile
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.authRoutes(module: AppModule) {
    post("/login") {
        val body = try {
            call.receive<LoginRequest>()
        } catch (_: Throwable) {
            call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid body"))
            return@post
        }
        println("Login attempt: username=${body.username}")
        val user = module.authenticate(body.username, body.password)
        if (user == null) {
            println("Login failed: user not found or wrong password")
            call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Invalid credentials"))
            return@post
        }
        println("Login successful: user=${user.username}")
        val token = module.jwt.generate(user.id, user.username, user.role)
        call.respond(LoginResponse(token.token, token.expiresAtEpochMs))
    }
}

fun Route.publicPrizeRoutes(module: AppModule) {
    get("/prizes") {
        call.respond(module.getAllPrizes())
    }
}

fun Route.userRoutes(module: AppModule) {
    authenticate("auth-jwt") {
        route("/users/me") {
            get {
                val principal = call.principal<JWTPrincipal>()!!
                val username = principal.payload.getClaim("username").asString()
                val user = module.getProfile(username)
                if (user == null) {
                    call.respond(HttpStatusCode.NotFound, ErrorResponse("Profile not found"))
                } else {
                    call.respond(UserProfile(user.id, user.username, user.role))
                }
            }
            get("/prizes") {
                val principal = call.principal<JWTPrincipal>()!!
                val uid = principal.payload.getClaim("uid").asInt()
                call.respond(module.getFavorites(uid))
            }
            post("/prizes/{prizeId}") {
                val principal = call.principal<JWTPrincipal>()!!
                val uid = principal.payload.getClaim("uid").asInt()
                val prizeId = call.parameters["prizeId"]?.toIntOrNull()
                if (prizeId == null) {
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("Bad prizeId"))
                    return@post
                }
                val ok = module.addFavorite(uid, prizeId)
                if (!ok) call.respond(HttpStatusCode.NotFound, ErrorResponse("Prize not found"))
                else call.respond(MessageResponse("Added"))
            }
            delete("/prizes/{prizeId}") {
                val principal = call.principal<JWTPrincipal>()!!
                val uid = principal.payload.getClaim("uid").asInt()
                val prizeId = call.parameters["prizeId"]?.toIntOrNull()
                if (prizeId == null) {
                    call.respond(HttpStatusCode.BadRequest, ErrorResponse("Bad prizeId"))
                    return@delete
                }
                val ok = module.removeFavorite(uid, prizeId)
                if (!ok) call.respond(HttpStatusCode.NotFound, ErrorResponse("Not in favorites"))
                else call.respond(MessageResponse("Removed"))
            }
        }
    }
}
