# ☀️ Orientador Solar

App nativa para Android que ayuda a **orientar e inclinar paneles solares** usando el GPS y los sensores
del teléfono, calcula los **ángulos recomendados por mes** para cualquier ubicación y guarda un
**registro de tus paneles** (datos eléctricos, dimensiones y limpieza).

- Lenguaje: Kotlin · Interfaz: Jetpack Compose (Material 3) · Base de datos: Room (SQLite)
- Android 8.0 (API 26) o superior · Funciona sin conexión y sin servicios de Google
- Interfaz en español

---

## Instalación rápida

1. Descarga `OrientadorSolar.apk` desde la sección **Releases** del repositorio
   (o desde **Actions → Compilar APK → Artifacts** para la última versión compilada).
2. Ábrelo en el teléfono. Android pedirá permitir la instalación desde «orígenes desconocidos»
   para el navegador o el gestor de archivos que uses.
3. Al abrir la app, concede el permiso de **ubicación** (necesario para el GPS y la corrección
   magnética).

---

## Secciones

### 1. Orientar (medición en vivo)

Apoya el teléfono **sobre la superficie del panel, con la pantalla hacia arriba**. La app muestra:

| Dato | Cómo se obtiene |
|---|---|
| **Inclinación** (0° horizontal, 90° vertical) | Ángulo entre la normal de la pantalla y la vertical, a partir del vector de rotación |
| **Orientación** (azimut, hacia dónde mira el panel) | Proyección horizontal de la normal, medida desde el **norte verdadero** |
| **Declinación magnética** | Modelo magnético mundial (WMM) incluido en Android, con la latitud, longitud y altitud del GPS |
| **Altitud barométrica** | Barómetro del teléfono, si lo tiene (también se usa si el GPS no da altitud) |
| **Precisión de la brújula** | Estado de calibración del magnetómetro, con aviso para calibrar (movimiento en «8») |

Además:
- Compara con el **óptimo del mes actual** o el **óptimo anual** (en la dirección elegida: óptima,
  al Sur o al Norte) y te dice cuántos grados
  **subir/bajar** el panel y cuántos **girarlo** (sentido horario/antihorario visto desde arriba).
  Se considera correcto con ±2° de inclinación y ±3° de orientación.
- Brújula gráfica (aguja = orientación actual, línea verde discontinua = objetivo) y nivel gráfico de la inclinación.
- Botón **Retener lectura** para congelar el valor y leerlo con calma.
- La pantalla se mantiene encendida mientras mides.

**Consejos de precisión**
- Aleja el teléfono de estructuras metálicas, imanes, inversores y cables con corriente: desvían la brújula.
- Si la precisión de la brújula aparece «Baja» o «Sin calibrar», mueve el teléfono en forma de 8 varias veces.
- Si el panel está casi horizontal (< ~2°), la orientación no está definida y se muestra «—».
- Quita fundas gruesas o con imán que impidan apoyar el teléfono plano.

### 2. Recomendado (ángulos por mes y ubicación)

Elige **GPS del teléfono** o escribe **coordenadas** en grados decimales
(latitud negativa = Sur, longitud negativa = Oeste). La app calcula:

- **Instalación fija**: la inclinación y orientación que maximizan la energía en todo el año,
  con la energía estimada (kWh/m²·año) y la ganancia si ajustaras el panel cada mes.
- **Tabla mensual**: inclinación y orientación óptimas, altura del sol al mediodía y energía diaria estimada.
- **Ajuste 2 veces al año** (abr-sep / oct-mar) y **4 veces al año** (trimestres).
- **Dirección del panel**: elige **Óptima**, **Al Sur** o **Al Norte**.
  - *Óptima*: detecta el hemisferio (en el norte el panel mira al **Sur**, en el sur mira al **Norte**);
    cerca del ecuador o entre los trópicos puede recomendar mirar al polo en algunos meses.
  - *Al Sur* / *Al Norte*: la orientación queda fija (180° / 0°) y solo se calcula la inclinación, para
    techos o estructuras que ya caen hacia un lado. Si ese mes el sol pasa del otro lado, la tabla
    indica **«Plano»** (0°) y la columna **% ópt.** muestra cuánto se pierde frente a la mejor orientación.
  - **Comparación Sur vs Norte**: inclinación fija anual, la del mes actual y la energía anual de cada dirección.
  - La dirección elegida se recuerda y también la usa la pantalla **Orientar** como objetivo.
- Aviso de inclinación mínima de 10° para que la lluvia ayude a limpiar el panel.

**Método de cálculo**: posición solar para el día representativo de cada mes (Klein), integrada en
pasos de 5 minutos; modelo de cielo despejado (radiación directa de Meinel con masa de aire de
Kasten-Young, difusa isotrópica de Liu-Jordan y reflejo del suelo con albedo 0,2). Se prueba cada
inclinación de -90° a 90° y se elige la de mayor energía. No tiene en cuenta sombras, nubosidad
local ni temperatura, así que la energía es un valor de referencia.

Ejemplos de óptimo anual: 40,4° N → 36° al Sur · 19,4° N → 18° al Sur · 33,4° S → 30° al Norte.

### 3. Paneles (registro local)

Guarda en el teléfono la información de cada tipo de panel:

- Modelo, fabricante, cantidad de módulos, ubicación de la instalación y notas
- **Potencia** máxima Pmax (W)
- **Tensiones**: Voc (circuito abierto) y Vmp (máxima potencia) en V
- **Corrientes**: Isc (cortocircuito) e Imp (máxima potencia) en A
- **Dimensiones**: largo, ancho y espesor (mm) y peso (kg)
- **Última limpieza** (con selector de fecha o «Limpiado hoy») y cada cuántos días limpiar

La app calcula el **área**, la **eficiencia** (Pmax / área·1000 W/m²) y el **factor de forma**
(Vmp·Imp / Voc·Isc), suma la potencia total instalada y avisa cuando toca limpiar.
Los datos se guardan solo en el teléfono (no se envían a ningún sitio).

---

## Permisos y sensores

| Permiso / sensor | Uso | ¿Obligatorio? |
|---|---|---|
| Ubicación precisa / aproximada | GPS para la latitud, longitud y declinación magnética | Recomendado (sin él puedes escribir las coordenadas) |
| Acelerómetro | Inclinación | Sí |
| Magnetómetro (brújula) | Orientación | Sí para la orientación |
| Giroscopio | Fusión de sensores más estable y rápida | No (mejora la precisión) |
| Barómetro | Altitud | No |

---

## Compilar desde el código

Requisitos: JDK 17 o superior y el SDK de Android con la plataforma API 35.

```bash
git clone https://github.com/CloverY5/orientador-solar.git
cd orientador-solar
# Indica dónde está el SDK (o abre el proyecto con Android Studio, que lo hace solo)
echo "sdk.dir=/ruta/a/Android/Sdk" > local.properties
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

También puedes abrir la carpeta con **Android Studio** y pulsar ▶ con el teléfono conectado por USB
(con la depuración USB activada).

Cada vez que se sube un cambio a GitHub, el workflow `.github/workflows/build.yml` ejecuta las pruebas,
compila el APK y lo deja en **Actions → Artifacts**. Al publicar un release
en GitHub (Releases → Draft a new release, con un tag nuevo `vX.Y`), compila ese tag y le adjunta
`OrientadorSolar.apk` automáticamente.

Versiones: Android Gradle Plugin 8.7.3 · Kotlin 2.0.21 · Gradle 8.11.1 · Compose BOM 2024.12.01 · Room 2.6.1.

## Estructura del código

```
app/src/main/java/com/solar/orientador/
├── MainActivity.kt          Navegación inferior entre las tres secciones
├── MainViewModel.kt         Estado compartido: ubicación, recomendaciones, paneles
├── sensors/
│   ├── OrientationTracker.kt  Fusión de sensores → inclinación y azimut; barómetro
│   └── LocationTracker.kt     GPS (LocationManager) y declinación magnética
├── solar/SolarCalc.kt       Geometría solar y búsqueda del ángulo óptimo
├── data/Panel.kt            Entidad Room, DAO y base de datos
└── ui/                      Pantallas Compose (medir, recomendado, paneles) y tema
app/src/test/…/SolarCalcTest.kt  Pruebas de los cálculos solares
```

## Limitaciones conocidas

- La precisión de la orientación depende de la calidad y calibración del magnetómetro del teléfono
  (típicamente ±2-5°). Para instalaciones críticas, contrasta con una referencia conocida.
- Las recomendaciones suponen cielo despejado y no tienen en cuenta sombras.
- Pantalla bloqueada en vertical.
