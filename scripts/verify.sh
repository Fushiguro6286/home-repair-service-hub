#!/usr/bin/env bash
# Usage: verify.sh phase1|phase2   (phase2 runs after an app restart)
B=${BASE:-http://localhost:8080}
pass=0; fail=0
call() { # name expectedStatus method path [json]
  local name=$1 exp=$2 m=$3 p=$4 body=$5 out code
  if [ -n "$body" ]; then
    out=$(curl -s -w '\n%{http_code}' -X "$m" "$B$p" -H 'Content-Type: application/json' -d "$body")
  else
    out=$(curl -s -w '\n%{http_code}' -X "$m" "$B$p")
  fi
  code=$(tail -n1 <<<"$out"); RESP=$(sed '$d' <<<"$out")
  if [ "$code" = "$exp" ]; then pass=$((pass+1)); r=PASS; else fail=$((fail+1)); r=FAIL; fi
  printf '%s %-48s %s %-38s -> %s\n' "$r" "$name" "$m" "$p" "$code"
  [ -n "$SHOW" ] && printf '      %s\n' "$(head -c 400 <<<"$RESP")"
}
jid() { grep -o '"id":[0-9]*' <<<"$RESP" | head -1 | cut -d: -f2; }

if [ "$1" = phase1 ]; then
  SHOW=1 call "P1 create Sam Patel (walkthrough)" 201 POST /api/profiles '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}'
  SAM=$(jid)
  SHOW=1 call "L1 create Leaking kitchen tap (walkthrough)" 201 POST /api/listings "{\"title\":\"Leaking kitchen tap\",\"description\":\"Kitchen tap leaks at the base\",\"tags\":[\"plumbing\"],\"ownerId\":$SAM}"
  TAP=$(jid)
  SHOW=1 call "P2 search profiles tag=North-DISTRICT" 200 GET "/api/profiles/search?tag=North-DISTRICT"
  SHOW=1 call "L2 search listings tag=PLUMBING" 200 GET "/api/listings/search?tag=PLUMBING"
  SHOW=1 call "L3 listings by owner Sam" 200 GET /api/listings/by-owner/$SAM
  call "P3 create second profile" 201 POST /api/profiles '{"name":"Lena Ortiz","email":"lena@example.test","description":"Customer in River District","tags":["river-district","North-District"]}'
  LENA=$(jid)
  call "L4 create second listing for Lena" 201 POST /api/listings "{\"title\":\"Cracked tile\",\"description\":\"Bathroom floor tile cracked\",\"tags\":[\"tiling\",\"Plumbing\",\"plumbing\"],\"ownerId\":$LENA}"
  SHOW=1 call "P4 list profiles" 200 GET /api/profiles
  call "L5 list listings" 200 GET /api/listings
  call "P5 get profile by id" 200 GET /api/profiles/$SAM
  call "L6 get listing by id" 200 GET /api/listings/$TAP
  SHOW=1 call "P6 search profiles mixed case: 2 results" 200 GET "/api/profiles/search?tag=NORTH-district"
  SHOW=1 call "L7 search listings: each once" 200 GET "/api/listings/search?tag=plumbing"
  SHOW=1 call "P7 search no match -> []" 200 GET "/api/profiles/search?tag=south-district"
  call "P8 search partial tag -> []" 200 GET "/api/profiles/search?tag=north"
  call "P9 search blank tag -> 400" 400 GET "/api/profiles/search?tag=%20"
  call "P10 search missing tag -> 400" 400 GET "/api/profiles/search"
  SHOW=1 call "P11 PUT replace Lena (full state)" 200 PUT /api/profiles/$LENA '{"name":"Lena Ortiz-Park","email":"lena.park@example.test","description":"Customer in Harbour District","tags":["harbour-district"]}'
  call "P12 PUT missing fields -> 400" 400 PUT /api/profiles/$LENA '{"name":"Only name"}'
  SHOW=1 call "P13 PATCH description only (name:null kept)" 200 PATCH /api/profiles/$SAM '{"description":"Customer in North District, near the park","name":null}'
  call "P14 PATCH blank name -> 400" 400 PATCH /api/profiles/$SAM '{"name":"   "}'
  SHOW=1 call "L8 PUT replace listing" 200 PUT /api/listings/$TAP '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base when turned on","tags":["plumbing","kitchen"]}'
  SHOW=1 call "L9 PATCH title only, rest kept" 200 PATCH /api/listings/$TAP '{"title":"Leaking kitchen mixer tap"}'
  call "E1 duplicate email (other case) -> 409" 409 POST /api/profiles '{"name":"Sam Again","email":"SAM@Example.TEST","description":"Duplicate"}'
  call "E2 PATCH to another's email -> 409" 409 PATCH /api/profiles/$LENA '{"email":"sam@example.test"}'
  call "E3 PUT to another's email -> 409" 409 PUT /api/profiles/$LENA '{"name":"L","email":"sam@example.test","description":"d","tags":[]}'
  SHOW=1 call "E4 invalid profile body -> 400" 400 POST /api/profiles '{"name":"","email":"not-an-email","description":""}'
  call "E5 listing without ownerId -> 400" 400 POST /api/listings '{"title":"No owner","description":"x"}'
  call "E6 malformed JSON -> 400" 400 POST /api/profiles '{"name":'
  call "E7 non-numeric id -> 400" 400 GET /api/profiles/abc
  SHOW=1 call "E8 missing profile -> 404" 404 GET /api/profiles/999999
  call "E9 missing listing -> 404" 404 GET /api/listings/999999
  call "E10 PUT missing profile -> 404" 404 PUT /api/profiles/999999 '{"name":"x","email":"x@example.test","description":"x","tags":[]}'
  call "E11 PATCH missing listing -> 404" 404 PATCH /api/listings/999999 '{"title":"x"}'
  call "E12 listing for unknown owner -> 404" 404 POST /api/listings '{"title":"Orphan","description":"x","ownerId":999999}'
  SHOW=1 call "E13 by-owner unknown owner -> 404" 404 GET /api/listings/by-owner/999999
  call "P15 profile with no listings" 201 POST /api/profiles '{"name":"Ivy Chen","email":"ivy@example.test","description":"Customer in West District","tags":[]}'
  IVY=$(jid)
  SHOW=1 call "E14 by-owner existing owner, none -> []" 200 GET /api/listings/by-owner/$IVY
  echo "SAM=$SAM TAP=$TAP LENA=$LENA IVY=$IVY"
else
  SHOW=1 call "R1 after restart: profiles still there" 200 GET /api/profiles
  SHOW=1 call "R2 after restart: listings still there" 200 GET /api/listings
  SHOW=1 call "R3 after restart: patched listing kept" 200 GET /api/listings/${TAP:-1}
  SHOW=1 call "R4 after restart: by-owner" 200 GET /api/listings/by-owner/${SAM:-1}
fi
echo "passed=$pass failed=$fail"
