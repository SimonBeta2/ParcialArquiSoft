#!/usr/bin/env bash
# Pruebas de funcionamiento del API de clima (requiere el stack levantado con docker compose).
# Uso: bash pruebas/pruebas.sh [URL_BASE]   (por defecto http://localhost:8080)
BASE="${1:-http://localhost:8080}"
OK=0; FAIL=0

prueba() { # nombre, código esperado, curl args...
  local nombre="$1" esperado="$2"; shift 2
  local codigo
  codigo=$(curl -s -o /tmp/resp.json -w "%{http_code}" "$@")
  if [ "$codigo" = "$esperado" ]; then
    echo "  [OK]   $nombre -> HTTP $codigo"; OK=$((OK+1))
  else
    echo "  [FAIL] $nombre -> HTTP $codigo (esperado $esperado)"; FAIL=$((FAIL+1)); cat /tmp/resp.json; echo
  fi
}

FECHA=$(date +%Y-%m-%dT%H:%M:%S)
BODY_V1='{"pais":"Colombia","ciudad":"Pereira","codigoPais":"CO","latitud":4.8133,"longitud":-75.6961,
 "temperatura":21.5,"sensacionTermica":22.0,"temperaturaMin":16,"temperaturaMax":26,"humedad":75,
 "presion":1012,"velocidadViento":9,"direccionViento":90,"nubosidad":50,"visibilidad":10,
 "descripcion":"Parcialmente nublado","fechaMedicion":"'"$FECHA"'"}'
BODY_V2='{"pais":"Chile","ciudad":"Santiago","codigoPais":"CL","latitud":-33.4489,"longitud":-70.6693,
 "temperatura":27.3,"humedad":35,"presion":1015,"velocidadViento":14,"direccionViento":225,
 "descripcion":"Soleado","indiceUv":10.5,"probabilidadLluvia":5}'

echo "== Puntos de entrada HATEOAS =="
prueba "GET /api/v1 (raíz navegable)" 200 "$BASE/api/v1"
prueba "GET /api/v2 (raíz navegable)" 200 "$BASE/api/v2"

echo "== GET clima por país y ciudad =="
prueba "v1 Medellín, Colombia (sin tilde)" 200 "$BASE/api/v1/clima?pais=colombia&ciudad=medellin"
prueba "v1 paginación page=1 size=3" 200 "$BASE/api/v1/clima?pais=Colombia&ciudad=Bogot%C3%A1&page=1&size=3"
prueba "v2 Lima, Perú" 200 "$BASE/api/v2/clima?pais=Per%C3%BA&ciudad=Lima&size=2"
prueba "v1 por id" 200 "$BASE/api/v1/clima/1"
prueba "v2 por id" 200 "$BASE/api/v2/clima/1"
prueba "ciudad inexistente -> 404" 404 "$BASE/api/v1/clima?pais=Colombia&ciudad=Gotham"
prueba "id inexistente -> 404" 404 "$BASE/api/v1/clima/999999"
prueba "falta parámetro ciudad -> 400" 400 "$BASE/api/v1/clima?pais=Colombia"
prueba "size fuera de rango -> 400" 400 "$BASE/api/v1/clima?pais=Colombia&ciudad=Medellin&size=500"
prueba "versión inexistente /api/v3 -> 404" 404 "$BASE/api/v3/clima?pais=Colombia&ciudad=Medellin"

echo "== POST registrar clima =="
prueba "v1 crear Pereira -> 201" 201 -X POST -H "Content-Type: application/json" -d "$BODY_V1" "$BASE/api/v1/clima"
prueba "v1 mismo registro -> 409" 409 -X POST -H "Content-Type: application/json" -d "$BODY_V1" "$BASE/api/v1/clima"
prueba "v2 crear Santiago -> 201" 201 -X POST -H "Content-Type: application/json" -d "$BODY_V2" "$BASE/api/v2/clima"
prueba "v2 sin coordenadas -> 400" 400 -X POST -H "Content-Type: application/json" \
  -d '{"pais":"Chile","ciudad":"Valparaíso","temperatura":20,"humedad":60,"descripcion":"Nublado"}' "$BASE/api/v2/clima"
prueba "datos inválidos -> 400" 400 -X POST -H "Content-Type: application/json" \
  -d '{"pais":"","ciudad":"X","temperatura":200,"humedad":150}' "$BASE/api/v1/clima"
prueba "min > max -> 422" 422 -X POST -H "Content-Type: application/json" \
  -d '{"pais":"Colombia","ciudad":"Cali","temperatura":25,"temperaturaMin":30,"temperaturaMax":20,"humedad":60,"descripcion":"Soleado"}' "$BASE/api/v1/clima"
prueba "Content-Type incorrecto -> 415" 415 -X POST -H "Content-Type: text/plain" -d 'hola' "$BASE/api/v1/clima"
prueba "método no permitido DELETE -> 405" 405 -X DELETE "$BASE/api/v1/clima"
prueba "consultar ciudad recién creada" 200 "$BASE/api/v1/clima?pais=Colombia&ciudad=Pereira"

echo "== Cache Redis (misma consulta 2 veces) =="
for i in 1 2; do
  t=$(curl -s -o /dev/null -w "%{time_total}" "$BASE/api/v1/clima?pais=Argentina&ciudad=Buenos%20Aires&size=10")
  echo "  intento $i: ${t}s"
done

echo "== Observabilidad =="
prueba "actuator health" 200 "$BASE/actuator/health"
prueba "métricas Prometheus" 200 "$BASE/actuator/prometheus"
prueba "OpenAPI v1" 200 "$BASE/v3/api-docs/v1"
prueba "OpenAPI v2" 200 "$BASE/v3/api-docs/v2"

echo
echo "Resultado: $OK OK, $FAIL fallidas"
[ "$FAIL" -eq 0 ]
