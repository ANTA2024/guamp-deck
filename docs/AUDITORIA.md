> *Nota: las rutas `evidence/` citadas aquí pertenecen al repositorio de desarrollo y no se publican; hay 4 capturas en `docs/screenshots/`. / Paths under `evidence/` are not published; see `docs/screenshots/`.*

# Auditoría adversarial (subagente independiente, solo lectura)

**v0.2.0: 56/100 — aprobación PARCIAL.** Funcionalidad 16/30 · Rendimiento 11/25 · Diseño 13/20 · Estabilidad 8/15 · Seguridad/reversibilidad 8/10.
Nodo Base intacto (sshd :8022, `99sshd.sh` con hash idéntico al respaldo), HOME predeterminado intacto, alias desactivado, sin secretos en git.

## Defectos reportados y estado en v0.3.0
| # | Sev. | Defecto | Estado |
|---|---|---|---|
| 1 | ALTO | «Fluidez UI» medía solo el vsync y leía /sys en el hilo UI | CORREGIDO: E/S en hilo de fondo; métrica renombrada a bloqueos; texto aclara su alcance |
| 2 | ALTO | Choreographer sin `removeFrameCallback` | CORREGIDO |
| 3 | ALTO | `parseLong` sin try/catch en cpufreq | CORREGIDO |
| 4 | MEDIO | Rotar dentro de un módulo dejaba la portada con el layout viejo | CORREGIDO y verificado (evidence/16) |
| 5 | MEDIO | `recreate()`/fontScale perdían la pila | PARCIAL: configChanges ampliado (fontScale, density, locale); cambio de tema sigue volviendo a la portada |
| 6 | MEDIO | Enfoque se pausa al ocultarse; Vibrator sin null-check | Vibrator CORREGIDO; limitación documentada, no resuelta |
| 7 | MEDIO | Búsqueda sin try/catch | CORREGIDO |
| 8 | MEDIO | Linterna sin TorchCallback | ABIERTO |
| 9 | MEDIO | Cámara/Archivos/Brillo con descripciones infladas; `<queries>` sobrantes | Descripciones y queries CORREGIDOS |
| 10 | MEDIO | Botón ORIGINAL engañoso en docs | Docs CORREGIDOS |
| 11 | MEDIO | Sin cajón de apps/widgets/recientes | ABIERTO; el README ya no lo vende como launcher completo |
| 12 | BAJO | Back en portada no hace nada | Sin cambio (intencional) |
| 13 | BAJO | Prueba de mando sin salida con solo mando | CORREGIDO (START) |
| 14 | BAJO | Accesibilidad (10–11 sp, Glyph, alturas fijas, sin probar) | ABIERTO |
| 15 | BAJO | Notas no atómicas | CORREGIDO (tmp + rename); sin autoguardado al teclear |
| 16 | BAJO | Informe exportado difícil de recuperar | ABIERTO |

Afirmaciones sin respaldo señaladas y corregidas: comparación PSS vs RSS (ahora PSS vs PSS), referencia a este archivo inexistente,
«9 APK» (son 10), pruebas citando «consola» (ahora hay `docs/medidas-v0.3.0.txt`), PASA con franja negra en horizontal.

**v0.3.0 no ha sido re-auditado: no se asigna nueva puntuación.**
