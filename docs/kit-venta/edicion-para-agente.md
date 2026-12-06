# Edición del video — instrucciones para el agente editor

> Copia de este archivo: `EDICION.md` en la carpeta del proyecto de video (`C:\Users\danie\Videos\NotariaX-video\`).
> Guion completo: [`guion-video.md`](guion-video.md).

Tu tarea es armar el video para el cliente (NotariaX) con las grabaciones de pantalla del teléfono, las voces y caras de los tres presentadores y los rótulos. Todo lo que necesitas está descrito en `proyecto-video.json`. **Lee el JSON completo antes de empezar.**

## 1. Carpeta del proyecto

```
NotariaX-video/
├── proyecto-video.json   # escenas, clips, eventos con su segundo, voces, rótulos y estilo
├── EDICION.md            # este archivo
├── clips/                # grabaciones del teléfono, vertical 1220×2712, sin audio
├── registros/            # registro original de cada toque (hora Unix | tipo | detalle)
├── recursos/             # logo-notariax.png, documento-final.png/.pdf, codigo.txt
├── voces/                # caras y voces de Daniel, Gabo y Javier (las graban ellos)
└── salida/               # aquí va el video final (créala si no existe)
```

## 2. Herramientas

- **ffmpeg** (si no está: `winget install Gyan.FFmpeg`). Python 3 para scripts auxiliares.
- Fuentes **Playfair Display** (portada, cierre) y **Montserrat** (rótulos y subtítulos). Son de Google Fonts (licencia OFL); descárgalas a `recursos/fuentes/` si no están instaladas.

## 3. Cómo leer `proyecto-video.json`

- `escenas[]`: van en orden, de la 0 (portada) a la 8 (cierre). Cada una trae:
  - `tiempo_objetivo`: dónde debería caer en el video final (orientativo; manda el largo de la voz).
  - `voz`: quién habla (`persona`), el `texto` exacto que lee y el `archivo_esperado` en `voces/`.
  - `rotulos`: textos que van sobre la imagen. Si un evento del clip es `marca` con detalle `rotulo: …`, ese rótulo entra en ese segundo; si no, repártelos en orden durante la escena.
  - `clips[]`: grabaciones del teléfono. La escena 2 tiene dos (`02a` y `02b`), que se unen seguidas.
    - `duracion_s`: largo real del archivo.
    - `recorte_sugerido`: desde dónde empieza lo útil (lo anterior se descarta).
    - `eventos[]`: `t` es el segundo **dentro del archivo** (margen ±0,5 s). Tipos: `tap` (toque), `escribe` (texto que aparece de golpe), `desliza`, `tecla`, `espera` (pantalla quieta para que se lea; el `detalle` dice qué se ve), `marca` (indicación para ti: rótulo o zoom), `firma` (se dibuja la firma).
  - `recursos[]` (escena 7): `documento-final.png` va al inicio de esa escena.
- `estilo`: colores y fuentes de la marca. `reparto`: escenas de cada presentador.

## 4. Pasos

1. **Normaliza los clips.** El teléfono graba a cuadros variables y deja de generar cuadros cuando la pantalla está quieta. Convierte cada clip a 30 fps constantes antes de cortar: `ffmpeg -i clips/escena-01.mp4 -vf fps=30 -c:v libx264 -crf 18 tmp/escena-01.mp4`.
2. **Comprueba los tiempos.** Saca un cuadro en 3 o 4 eventos por clip (`ffmpeg -ss <t> -i clip -frames:v 1 x.png`) y mira que la pantalla coincida con el `detalle`. Si hay un desfase constante, corrígelo para todo el clip.
3. **Limpia cada clip:**
   - Recorta según `recorte_sugerido`. **El primer segundo de `escena-01` muestra la pantalla de inicio del teléfono del dueño: no puede aparecer.**
   - Entre toques hay ~2–3 s de pantalla quieta (el robot que manejó el teléfono tarda en leer la pantalla). Acórtalos a ~0,6 s, salvo los de tipo `espera`, que son para leer.
   - Acelera al doble los tramos de `escribe` en formularios largos, el marcado del checklist (escena 6) y la `firma` si hace falta. Nunca más de ×2 en pantallas con texto para leer.
   - Zoom suave (×1,6, 1,5 s) donde una `marca` dice `zoom:`.
4. **Ajusta cada escena a su voz.** El largo de la escena = largo de la voz + 0,5 s. Si el clip sobra, acorta esperas o acelera tramos sin lectura; si falta, congela el último cuadro (`tpad=stop_mode=clone:stop_duration=N`). La voz no se acelera.
5. **Voces y caras** (`voces/voz-<persona>-escena-NN.mp4`; si hay `-toma2`, `-toma3`…, usa la última):
   - Corta el silencio inicial (los primeros ~3 s son silencio a propósito, sirven de muestra de ruido) y las frases repetidas: cuando alguien se equivoca, hace una pausa y repite la frase completa; quédate con la segunda.
   - Audio: reducción de ruido suave (`afftdn`) y volumen parejo (`loudnorm=I=-16:TP=-1.5:LRA=11`).
   - Si falta la voz de una escena, no la inventes: deja la escena con rótulos y anótalo en el informe final.
6. **Composición 16:9 (1920×1080)**, fondo `#0A0A0A`:
   - Teléfono: recorta 44 px a cada lado (`crop=1132:2712:44:0`, quita una manija gris que MIUI muestra a la izquierda), escálalo a 1000 px de alto, esquinas redondeadas, centrado a la izquierda (x ≈ 380).
   - Cara de quien habla: recuadro redondeado de ~520×520 a la derecha, arriba, con borde dorado de 3 px. Debajo de la cara, su nombre en Montserrat 28 px color crema `#F4F0E8`.
   - Rótulos: a la derecha, bajo el nombre, Montserrat semibold 44 px en dorado `#D8B274`, máximo 2 líneas, al menos 2,5 s en pantalla, entrada con fundido de 0,3 s.
   - Portada (escena 0) y cierre (escena 8): sin teléfono. Logo `recursos/logo-notariax.png` centrado, textos en Playfair Display. Si hay tomas de cara para el cierre, los tres van en pantalla dividida y luego el logo.
   - Escena 7: muestra `recursos/documento-final.png` 4 s, con zoom lento al pie (sello, código y QR), antes del clip de verificación.
7. **Subtítulos.** Se genera el SRT con el `texto` de cada voz, frase por frase, repartido según la duración de cada frase en el audio (si hay Whisper disponible, úsalo solo para alinear tiempos; el texto manda). Se queman abajo al centro, Montserrat 36 px blanco sobre franja negra al 60 %.
8. **Música** (opcional): solo si hay un archivo con licencia libre en `recursos/musica/`. Va al 10–15 % bajo la voz y sube en la portada y el cierre.
9. **Exporta** `salida/notariax-video.mp4`: H.264, 1920×1080, 30 fps, AAC 192 kbps, `-movflags +faststart`. Saca también `salida/notariax-video-vertical.mp4` (1080×1920: el teléfono a pantalla completa, cara en círculo arriba a la derecha) si te lo piden.

## 5. Revisión antes de entregar

- [ ] Dura menos de 5 minutos.
- [ ] No aparece la pantalla de inicio del teléfono ni nada personal (notificaciones, otras apps, archivos).
- [ ] Se ve y se oye que las firmas y la validación son simuladas (aviso «Simulación — MVP académico» y la voz).
- [ ] Solo datos ficticios: Valentina Ficticia, RUT 12345678-5 y el código NX de `recursos/codigo.txt`.
- [ ] Cada rótulo se lee completo; los subtítulos coinciden con la voz.
- [ ] Volumen parejo entre los tres presentadores.

Al terminar, escribe `salida/INFORME.md` con lo que hiciste, lo que faltó (por ejemplo, voces que no estaban) y los comandos usados, para poder repetir la edición si se graba una toma nueva.
