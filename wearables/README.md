# DeltaX Field Vision — lentes Meta
Prioridad Panamá: árboles, cultivos, hojas, aves y otros animales. Alcance de cuatro países: PAN, SLV, PER, DOM.
## Implementación de prueba
Android nativo (DAT 1.1.1), registro de lentes, permiso, sesión de cámara, captura a demanda, pregunta escrita o dictada con reconocedor del teléfono, envío explícitamente confirmado a servidor privado HTTPS, respuesta visual y síntesis de voz Android. Enrutamiento de audio a lentes Bluetooth depende del teléfono/dispositivo; no se afirma que el micrófono de lentes o activación verbal directa estén integrados. La cámara se detiene al salir. No se solicita audio en segundo plano. HEIC convertido a JPEG; orientación EXIF aún pendiente de prueba.
## Fuentes
- [SDK oficial Meta](https://github.com/meta/meta-wearables-dat-android/tree/ac96bd402621789c2b88ee5e3d504a96c76cbf9a) y [CameraAccess](https://github.com/meta/meta-wearables-dat-android/tree/ac96bd402621789c2b88ee5e3d504a96c76cbf9a/samples/CameraAccess), versión 1.1.1, 08-12-2026.
- [OpenAI Responses API](https://developers.openai.com/api/reference/responses/overview), motor visual configurable; no clave en aplicación ni repositorio. Plus no incluye facturación API. Se solicita store=false, pero ello no garantiza ausencia de retención por el proveedor.
- [GBIF](https://www.gbif.org/) y [Smithsonian Tropical Research Institute Panamá](https://stri.si.edu/): referencias previstas para corroboración, todavía no conectadas al asistente visual. No se usa distribución nacional como prueba de especie local.
## Puesta en marcha
Servidor: Python 3, variables de entorno OPENAI_API_KEY, DX_VISION_MODEL (modelo con visión autorizado), DX_FIELD_TOKEN (secreto aleatorio), python server.py. Solo escucha localhost:8766. Implementar proxy HTTPS privado con límites, autenticación y control de consumo antes de exponerlo. No subir credenciales.
Android: JDK 17, SDK 36, Gradle 8.14.1. Activar modo desarrollador de Meta AI solo para prueba, registrar aplicación y conceder permisos; producción requiere registro/autorización Meta. Introducir URL HTTPS /analyze y token privado en pantalla. No hay credenciales precargadas. 
## Estado
Código inicial, build en CI, no APK instalado ni prueba con hardware. Captura y consulta visual requieren servidor desplegado y claves. No diagnosticar enfermedades ni afirmar identificación taxonómica inequívoca. No se han conectado SAM3/DINOv3 ni un catálogo taxonómico panameño especializado. Verificar captura, orientación, dictado y audio real con los lentes del usuario. 
