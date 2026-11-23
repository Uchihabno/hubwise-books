import wave, subprocess, soundfile as sf
from kokoro_onnx import Kokoro
from piper import PiperVoice
T = {
 "santa": "Olá! Eu sou o Santa, uma das vozes do Râb-uáiz búks. Era uma vez um livro que ganhou voz.",
 "faber": "Olá! Eu sou o Faber. Comigo, seus livros ganham uma leitura clara e firme, no seu ritmo.",
 "cadu":  "Olá! Eu sou o Cadu. Escolha um livro e deixe que eu conto a história pra você.",
}
k = Kokoro("kokoro-v1.0.onnx", "voices-v1.0.bin")
s, sr = k.create(T["santa"], voice="pm_santa", speed=1.0, lang="pt-br"); sf.write("santa.wav", s, sr)
for v in ["faber", "cadu"]:
    pv = PiperVoice.load(f"pt_BR-{v}-medium.onnx")
    with wave.open(f"{v}.wav", "wb") as w: pv.synthesize_wav(T[v], w)
dst = "/home/claude/hubwise-books/src/assets/voices"
import os; os.makedirs(dst, exist_ok=True)
for v in T:
    subprocess.run(["ffmpeg","-loglevel","error","-y","-i",f"{v}.wav","-ac","1","-ar","22050","-codec:a","libmp3lame","-b:a","48k",f"{dst}/{v}.mp3"], check=True)
    print(v, os.path.getsize(f"{dst}/{v}.mp3"))
