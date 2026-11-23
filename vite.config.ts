import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { viteSingleFile } from 'vite-plugin-singlefile'

// O plugin "singlefile" junta JS, CSS e fontes num único index.html.
// Assim o protótipo pode ser publicado como uma página só, sem servidor.
export default defineConfig({
  plugins: [react(), viteSingleFile()],
})
