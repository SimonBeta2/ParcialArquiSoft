import { useEffect, useState } from 'react'
import { llamar, relativo } from './api.js'

const FORM_INICIAL = {
  pais: 'Colombia', ciudad: 'Medellín', codigoPais: 'CO', latitud: '6.2442', longitud: '-75.5812',
  temperatura: '24.5', sensacionTermica: '25.3', temperaturaMin: '17', temperaturaMax: '28',
  humedad: '68', presion: '1013', velocidadViento: '11.5', direccionViento: '200', nubosidad: '40',
  visibilidad: '10', descripcion: 'Parcialmente nublado', indiceUv: '7.5', probabilidadLluvia: '35',
}

const NUMERICOS = ['latitud', 'longitud', 'temperatura', 'sensacionTermica', 'temperaturaMin', 'temperaturaMax',
  'humedad', 'presion', 'velocidadViento', 'direccionViento', 'nubosidad', 'visibilidad', 'indiceUv', 'probabilidadLluvia']

const CAMPOS = [
  ['pais', 'País'], ['ciudad', 'Ciudad'], ['codigoPais', 'Código país'], ['latitud', 'Latitud'],
  ['longitud', 'Longitud'], ['temperatura', 'Temperatura °C'], ['sensacionTermica', 'Sensación °C'],
  ['temperaturaMin', 'Mín °C'], ['temperaturaMax', 'Máx °C'], ['humedad', 'Humedad %'],
  ['presion', 'Presión hPa'], ['velocidadViento', 'Viento km/h'], ['direccionViento', 'Dirección viento °'],
  ['nubosidad', 'Nubosidad %'], ['visibilidad', 'Visibilidad km'], ['descripcion', 'Descripción'],
  ['indiceUv', 'Índice UV (v2)'], ['probabilidadLluvia', 'Prob. lluvia % (v2)'],
]

function icono(desc = '') {
  const d = desc.toLowerCase()
  if (d.includes('lluvia') || d.includes('tormenta')) return '🌧️'
  if (d.includes('nublado') && d.includes('parcial')) return '⛅'
  if (d.includes('nublado') || d.includes('nubes')) return '☁️'
  if (d.includes('nieve')) return '❄️'
  return '☀️'
}

function fecha(iso) {
  return iso ? new Date(iso).toLocaleString('es-CO', { dateStyle: 'medium', timeStyle: 'short' }) : '—'
}

function Estado({ r }) {
  if (!r) return null
  const clase = r.status < 300 ? 'ok' : r.status < 500 ? 'warn' : 'err'
  return (
    <div className="estado">
      <span className={`badge ${clase}`}>{r.status}</span>
      <code>{r.metodo} {relativo(r.url)}</code>
      <span className="ms">{r.ms} ms</span>
    </div>
  )
}

function Links({ links, onNavegar }) {
  if (!links) return null
  return (
    <div className="links">
      <h4>_links (HATEOAS)</h4>
      <ul>
        {Object.entries(links).map(([rel, l]) => (
          <li key={rel}>
            <span className="rel">{rel}</span>
            {l.templated
              ? <code>{relativo(l.href)}</code>
              : <a href="#" onClick={(e) => { e.preventDefault(); onNavegar(l.href) }}>{relativo(l.href)}</a>}
          </li>
        ))}
      </ul>
    </div>
  )
}

function TarjetaClima({ c, version, onNavegar }) {
  const v2 = version === 'v2'
  const temp = v2 ? c.temperatura?.celsius : c.temperatura
  return (
    <article className="tarjeta">
      <div className="tarjeta-top">
        <span className="icono">{icono(c.descripcion)}</span>
        <div>
          <div className="temp">{temp}°C {v2 && <small>/ {c.temperatura?.fahrenheit}°F</small>}</div>
          <div className="desc">{c.descripcion}</div>
        </div>
      </div>
      <dl>
        <dt>Medición</dt><dd>{fecha(c.fechaMedicion)}</dd>
        <dt>Humedad</dt><dd>{c.humedad}%</dd>
        <dt>Viento</dt><dd>{v2 ? `${c.viento?.velocidadKmh ?? '—'} km/h ${c.viento?.direccionCardinal ?? ''}` : `${c.velocidadViento ?? '—'} km/h`}</dd>
        <dt>Presión</dt><dd>{c.presion ?? '—'} hPa</dd>
        {v2 && <><dt>UV</dt><dd>{c.indiceUv ? `${c.indiceUv.valor} (${c.indiceUv.nivel})` : '—'}</dd></>}
        {v2 && <><dt>Lluvia</dt><dd>{c.probabilidadLluvia ?? '—'}%</dd></>}
      </dl>
      <div className="tarjeta-links">
        {Object.entries(c._links || {}).map(([rel, l]) => (
          <button key={rel} className="chip" onClick={() => onNavegar(l.href)}>{rel}</button>
        ))}
      </div>
    </article>
  )
}

export default function App() {
  const [version, setVersion] = useState('v1')
  const [pais, setPais] = useState('Colombia')
  const [ciudad, setCiudad] = useState('Medellín')
  const [size, setSize] = useState(4)
  const [resp, setResp] = useState(null)
  const [ciudades, setCiudades] = useState([])
  const [form, setForm] = useState(FORM_INICIAL)
  const [respPost, setRespPost] = useState(null)
  const [verJson, setVerJson] = useState(false)

  const cargarCiudades = async () => {
    const r = await llamar('/api/v1/ciudades?size=50')
    setCiudades(r.cuerpo?._embedded?.ciudades || [])
  }

  useEffect(() => { cargarCiudades(); buscar() }, [])

  const navegar = async (href) => setResp(await llamar(relativo(href)))

  const buscar = async (e) => {
    e?.preventDefault()
    const q = new URLSearchParams({ pais, ciudad, page: 0, size })
    setResp(await llamar(`/api/${version}/clima?${q}`))
  }

  const registrar = async (e) => {
    e.preventDefault()
    const body = {}
    for (const [k, v] of Object.entries(form)) {
      if (v === '' || v == null) continue
      if (version === 'v1' && (k === 'indiceUv' || k === 'probabilidadLluvia')) continue
      body[k] = NUMERICOS.includes(k) ? Number(v) : v
    }
    const r = await llamar(`/api/${version}/clima`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body),
    })
    setRespPost(r)
    if (r.ok) cargarCiudades()
  }

  const cuerpo = resp?.cuerpo
  const climas = cuerpo?._embedded?.climas || (cuerpo?.id ? [cuerpo] : [])
  const pagina = cuerpo?.page
  const L = cuerpo?._links || {}

  return (
    <div className="app">
      <header>
        <h1>🌦️ Clima API</h1>
        <div className="versiones">
          <span>Versión del API:</span>
          {['v1', 'v2'].map((v) => (
            <button key={v} className={version === v ? 'activo' : ''} onClick={() => setVersion(v)}>/api/{v}</button>
          ))}
          <a href="/swagger-ui.html" target="_blank" rel="noreferrer">Swagger ↗</a>
          <a href="/arquitectura.html" target="_blank" rel="noreferrer">Arquitectura C4 ↗</a>
        </div>
      </header>

      <main>
        <section className="panel">
          <h2>Consultar clima <small>GET /api/{version}/clima</small></h2>
          <form onSubmit={buscar} className="busqueda">
            <label>País<input value={pais} onChange={(e) => setPais(e.target.value)} required /></label>
            <label>Ciudad<input value={ciudad} onChange={(e) => setCiudad(e.target.value)} required /></label>
            <label>Por página
              <select value={size} onChange={(e) => setSize(Number(e.target.value))}>
                {[2, 4, 6, 10, 20].map((n) => <option key={n}>{n}</option>)}
              </select>
            </label>
            <button type="submit">Buscar</button>
          </form>

          <div className="ciudades">
            {ciudades.map((c) => (
              <button key={c.id} className="chip" onClick={() => { setPais(c.pais); setCiudad(c.nombre) }}>
                {c.nombre}, {c.pais}
              </button>
            ))}
          </div>

          <Estado r={resp} />

          {resp && !resp.ok && cuerpo && (
            <div className="error">
              <strong>{cuerpo.title}</strong> — {cuerpo.detail}
              {cuerpo.errores && <ul>{Object.entries(cuerpo.errores).map(([k, v]) => <li key={k}><b>{k}</b>: {v}</li>)}</ul>}
            </div>
          )}

          {resp?.ok && (
            <>
              {pagina && (
                <div className="paginacion">
                  <button disabled={!L.first} onClick={() => navegar(L.first.href)}>⏮ first</button>
                  <button disabled={!L.prev} onClick={() => navegar(L.prev.href)}>◀ prev</button>
                  <span>Página {pagina.number + 1} de {Math.max(pagina.totalPages, 1)} · {pagina.totalElements} registros</span>
                  <button disabled={!L.next} onClick={() => navegar(L.next.href)}>next ▶</button>
                  <button disabled={!L.last} onClick={() => navegar(L.last.href)}>last ⏭</button>
                </div>
              )}
              <div className="grid">
                {climas.map((c) => <TarjetaClima key={c.id} c={c} version={relativo(resp.url).includes('/v2/') ? 'v2' : 'v1'} onNavegar={navegar} />)}
                {cuerpo?.nombre && <article className="tarjeta"><h3>{cuerpo.nombre}, {cuerpo.pais}</h3><p>Lat {cuerpo.latitud} · Lon {cuerpo.longitud}</p></article>}
              </div>
              <Links links={L} onNavegar={navegar} />
            </>
          )}

          {resp && (
            <details open={verJson} onToggle={(e) => setVerJson(e.target.open)}>
              <summary>Ver respuesta JSON</summary>
              <pre>{JSON.stringify(cuerpo, null, 2)}</pre>
            </details>
          )}
        </section>

        <section className="panel">
          <h2>Registrar clima <small>POST /api/{version}/clima</small></h2>
          <form onSubmit={registrar} className="registro">
            {CAMPOS.filter(([k]) => version === 'v2' || !['indiceUv', 'probabilidadLluvia'].includes(k)).map(([k, etiqueta]) => (
              <label key={k}>{etiqueta}
                <input value={form[k]} onChange={(e) => setForm({ ...form, [k]: e.target.value })} />
              </label>
            ))}
            <button type="submit">Registrar</button>
          </form>
          <Estado r={respPost} />
          {respPost && (
            <>
              {respPost.location && <p className="location">Location: <code>{relativo(respPost.location)}</code></p>}
              {!respPost.ok && respPost.cuerpo?.errores && (
                <div className="error"><ul>{Object.entries(respPost.cuerpo.errores).map(([k, v]) => <li key={k}><b>{k}</b>: {v}</li>)}</ul></div>
              )}
              <pre>{JSON.stringify(respPost.cuerpo, null, 2)}</pre>
            </>
          )}
        </section>
      </main>

      <footer>
        Observabilidad: <a href="http://localhost:3001" target="_blank" rel="noreferrer">Grafana</a> ·{' '}
        <a href="http://localhost:9090" target="_blank" rel="noreferrer">Prometheus</a> ·{' '}
        <a href="http://localhost:9411" target="_blank" rel="noreferrer">Zipkin</a>
      </footer>
    </div>
  )
}
