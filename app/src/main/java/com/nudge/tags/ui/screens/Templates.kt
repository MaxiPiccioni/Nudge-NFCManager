package com.nudge.tags.ui.screens

import com.nudge.tags.nfc.Kind
import com.nudge.tags.nfc.Mirror

/** Punto de partida por vertical. {base} = URL base de Ajustes; {n} y {uid} se resuelven al grabar. */
class Tpl(
    val name: String, val desc: String, val kind: Kind, val v1: String, val v2: String = "",
    val mirror: Mirror = Mirror.NONE, val label: String, val category: String,
)

val Templates = listOf(
    Tpl("Carnet de socio", "Gimnasios y studios. Cuenta cada vez que el socio apoya el chip.", Kind.URL, "{base}/socio/{uid}", mirror = Mirror.COUNTER, label = "Socio {n}", category = "Gimnasio"),
    Tpl("Llavero de taller", "Historial del auto con un toque.", Kind.URL, "{base}/auto/{uid}", label = "Auto {n}", category = "Taller"),
    Tpl("Cartel de departamento", "Fotos y precio; el contador muestra cuántos lo escanearon.", Kind.URL, "{base}/depto/{n}", mirror = Mirror.COUNTER, label = "Cartel {n}", category = "Departamentos"),
    Tpl("Garantía de equipo", "Factura y garantía de lo que vendés.", Kind.URL, "{base}/garantia/{uid}", label = "Garantía {n}", category = "Tienda de tecnología"),
    Tpl("Mesa de local", "Llamar al mozo o pedir la cuenta.", Kind.URL, "{base}/mesa/{n}", label = "Mesa {n}", category = "Gastronomía"),
    Tpl("Autenticidad de producto", "UID y contador en el enlace: tu servidor detecta copias.", Kind.URL, "{base}/verificar", mirror = Mirror.BOTH, label = "Producto {n}", category = "Autenticidad"),
    Tpl("WhatsApp de contacto", "Abre un chat con el mensaje ya escrito.", Kind.WHATSAPP, "", "Hola, vi tu tarjeta y quiero consultar…", label = "Contacto {n}", category = "General"),
)
