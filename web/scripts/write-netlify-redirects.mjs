import { writeFileSync, mkdirSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = dirname(fileURLToPath(import.meta.url))
const distDir = join(__dirname, '..', 'dist')
mkdirSync(distDir, { recursive: true })

const apiOrigin = (process.env.API_ORIGIN || '').replace(/\/$/, '')

const lines = []
if (apiOrigin) {
  lines.push(`# Proxy API to Render`)
  lines.push(`/api/*  ${apiOrigin}/api/:splat  200`)
  lines.push('')
}
lines.push(`# SPA fallback`)
lines.push(`/*    /index.html   200`)
lines.push('')

writeFileSync(join(distDir, '_redirects'), lines.join('\n'), 'utf8')
console.log(
  apiOrigin
    ? `Wrote Netlify _redirects proxying /api → ${apiOrigin}`
    : 'Wrote Netlify _redirects (SPA only; set API_ORIGIN to proxy /api)'
)
