# Sem regras extras por enquanto: Room, Compose e DataStore já trazem as suas.
# PdfBox-Android: classes opcionais de imagem JPEG2000 que não usamos
-dontwarn com.gemalto.jp2.JP2Decoder
-dontwarn com.gemalto.jp2.JP2Encoder

# sherpa-onnx: o código nativo chama classes e campos Kotlin por nome (JNI)
-keep class com.k2fsa.sherpa.onnx.** { *; }
