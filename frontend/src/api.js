// Cliente HTTP mínimo. Devuelve status, tiempo y cuerpo para mostrarlos en la UI.
export async function llamar(url, opciones = {}) {
  const inicio = performance.now()
  const res = await fetch(url, {
    ...opciones,
    headers: { Accept: 'application/hal+json', ...(opciones.headers || {}) },
  })
  const ms = Math.round(performance.now() - inicio)
  let cuerpo = null
  const texto = await res.text()
  try {
    cuerpo = texto ? JSON.parse(texto) : null
  } catch {
    cuerpo = texto
  }
  return { status: res.status, ok: res.ok, ms, cuerpo, location: res.headers.get('Location'), url, metodo: opciones.method || 'GET' }
}

// Convierte un href absoluto del API en una ruta relativa, para que funcione
// detrás de cualquier proxy (Nginx en Docker o Vite en desarrollo).
export function relativo(href) {
  try {
    const u = new URL(href, window.location.origin)
    return u.pathname + u.search
  } catch {
    return href
  }
}
