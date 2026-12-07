# DeltaX-Leaf
Aplicación de reconocimiento visual de hojas agrícolas, inspirada en el verificador de billetes. Analiza una foto, compara la forma, los bordes y las nervaduras con imágenes de referencia y muestra las coincidencias más probables con su nivel de confianza.

## Aplicación

Sirve este directorio con `python3 -m http.server 8150` y abre `http://localhost:8150`. Selecciona el país y sigue los requisitos de carga de la interfaz. El procesamiento se realiza en el navegador.

## Preparación de modelos autorizados

El adaptador `model_preflight.py` inventaría archivos locales de los tres modelos oficiales aprobados por el titular (SAM 3, DINOv3 ViT-S/16 y ViT-B/16), calcula SHA-256 y comprueba presencia de shards declarados. No descarga nada, no accede a credenciales, no autentica el origen de los pesos ni ejecuta inferencia. Requiere snapshots Transformers con configuración y pesos safetensors. Mantener pesos, credenciales y evidencia privada fuera de GitHub. La comparación de siluetas existente sigue siendo independiente. Pruebas: `python -m unittest discover -s tests -p test_model_preflight.py`. Pendiente descarga autorizada, cotejo de hashes oficiales cuando existan, inferencia de modelos, integración de segmentación y embeddings y validación botánica. No se declara terminado.
