package com.example.nobelserver

import com.example.nobelserver.di.AppModule
import com.example.nobelserver.plugins.configureAuthentication
import com.example.nobelserver.plugins.configureCORS
import com.example.nobelserver.plugins.configureCallLogging
import com.example.nobelserver.plugins.configureContentNegotiation
import com.example.nobelserver.plugins.configureStatusPages
import com.example.nobelserver.routing.authRoutes
import com.example.nobelserver.routing.publicPrizeRoutes
import com.example.nobelserver.routing.userRoutes
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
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
        get("/") { call.respondText("Nobel API · Module 6 · Task 5 (PostgreSQL)") }

        get("/openapi.yaml") {
            val stream = this::class.java.classLoader.getResourceAsStream("openapi.yaml")
            if (stream == null) call.respond(HttpStatusCode.NotFound)
            else call.respondBytes(stream.readBytes(), ContentType("application", "yaml"))
        }
        get("/docs") {
            val stream = this::class.java.classLoader.getResourceAsStream("redoc.html")
            if (stream == null) call.respond(HttpStatusCode.NotFound)
            else call.respondBytes(stream.readBytes(), ContentType.Text.Html)
        }

        authRoutes(deps)
        publicPrizeRoutes(deps)
        userRoutes(deps)
    }
}
