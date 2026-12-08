# Rutina

App Android (tema oscuro) que arma tu día sola a partir de tu turno de trabajo:
gym, comidas, Uber, lectura, llamada y hora de dormir para tus 8 h.

| Hoy | Gym | Semana | Progreso |
|---|---|---|---|
| ![](docs/today.png) | ![](docs/gym.png) | ![](docs/week.png) | ![](docs/progress.png) |

## Instalar en el teléfono
1. Descarga `dist/Rutina.apk` en el teléfono.
2. Ábrelo y permite "instalar apps de origen desconocido" si te lo pide.
3. Abre Rutina y acepta las notificaciones.
4. Widget: mantén pulsada la pantalla de inicio → Widgets → **Rutina de hoy**.

Las versiones nuevas se instalan encima sin perder tus datos (todas se firman con `keystore/rutina.jks`).

## Cómo funciona
- **Turno** (Mañana 10–4 · Noche 4–10, J-V-S hasta 11 · Libre): lo marcas en *Semana* o en *Hoy*.
- **Salida distinta** (p. ej. 5 pm) o **"Salí ahora"**: el resto del día se reacomoda.
- **Sueño primero**: la hora de dormir se calcula desde la hora a la que te levantas al día siguiente.
  Si el Uber choca con las 8 h, se recorta y avisa.
- **Gym L-V** con rotación Torso / Pierna A / Empuje / Tirón / Pierna B. Si faltas, al día siguiente toca el que faltó.
- **Mis cosas** (Ajustes): añade tareas propias; la app les busca hueco.
- Mantén pulsada una tarjeta para **saltarla hoy** y liberar ese tiempo.

## Compilar
```
./gradlew assembleRelease     # APK en app/build/outputs/apk/release/
./gradlew testDebugUnitTest   # pruebas del motor de horarios
./gradlew recordPaparazziDebug  # capturas de pantalla
```
