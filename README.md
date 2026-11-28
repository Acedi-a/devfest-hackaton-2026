# devfest-hackaton-2026

## Cámara y conexión

- Al tocar **Leer un papel**, Abue pide permiso de cámara si aún no lo tiene.
  Si Android ya no muestra la solicitud, habilítelo en **Ajustes → Aplicaciones → Abue → Permisos**.
- Si la foto se toma pero Abue no logra conectarse a Gemini, pruebe con una red Wi-Fi
  funcional. Si solo falla con datos móviles y el registro muestra un proxy que no
  responde, revise con el operador el APN de internet. Abue usa el proxy de la red
  configurado en Android.

## Modelos Gemini

Abue llama a la Gemini Developer API directamente con OkHttp. El modelo
configurado para fotos y chat es `gemini-3.8-flash`. La clave se lee de
`local.properties` o `.env` y queda incluida en el APK: úselo solo para pruebas
internas. En el build `debug`, un fallo HTTP muestra el código y el mensaje de
Gemini con la clave ocultada si aparece en el mensaje.

- **`gemini-3.8-flash`**: Abue envía el JPEG en `contents[].parts[].inlineData`
  a `models/gemini-3.8-flash:generateContent`, con `thinkingLevel: "low"`.
  Para el análisis, pide JSON estructurado en `generationConfig.responseFormat.text`;
  para el chat, pide texto. Consulte la [ficha de Gemini 3.8 Flash](https://aistudio.google.com/docs/models/gemini-3.8-flash)
  y el [ejemplo REST de salida estructurada](https://aistudio.google.com/docs/structured-output?generate-content=true&lang=rest).
- **`gemini-3.5-flash-lite`**: reemplazo de 2.5 Flash que
  [Google recomienda](https://aistudio.google.com/docs/deprecations#gemini-2.5-flash-models).
  No está configurado en Abue.

El [SDK oficial de Kotlin](https://github.com/googleapis/kotlin-genai) también
soporta Android, pero no es necesario para cambiar de modelo. Para publicar,
use un backend que guarde la clave o evalúe [Firebase AI Logic con App Check](https://firebase.google.com/docs/ai-logic/app-check).
Firebase no está integrado en Abue.

Abue ya redimensiona la foto a un máximo de 1280 px en su lado largo y la
comprime a JPEG con calidad 85. Cambiar de modelo, SDK o tamaño de foto no
arregla un proxy de red que no responde.
