package com.example.modoguardian.model

enum class Role {
    ADMINISTRADOR,
    SUPERVISOR,
    OPERADOR,
    AUDITOR;

    val puedeGestionarIncidentes: Boolean
        get() = this != AUDITOR
}