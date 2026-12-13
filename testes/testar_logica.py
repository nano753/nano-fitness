#!/usr/bin/env python3
"""Espelho em Python da lógica de Geo/AntiTrapaca (Kotlin) para testar sem Android.
Rode: python3 testes/testar_logica.py
"""
import math

LIMITES = {"CAMINHADA": 12.0, "CORRIDA": 28.0, "BIKE": 60.0}

def distancia_km(a, b):
    r = 6371.0
    dlat = math.radians(b[0] - a[0]); dlon = math.radians(b[1] - a[1])
    lat1 = math.radians(a[0]); lat2 = math.radians(b[0])
    h = math.sin(dlat/2)**2 + math.cos(lat1)*math.cos(lat2)*math.sin(dlon/2)**2
    return 2 * r * math.atan2(math.sqrt(h), math.sqrt(1-h))

def avaliar(modalidade, rota, distancia, duracao_s):
    limite = LIMITES[modalidade]
    maior_seq = seq = 0
    max_kmh = 0.0
    for a, b in zip(rota, rota[1:]):
        seg = (b[2] - a[2]) / 1000.0
        if seg > 0:
            kmh = distancia_km(a, b) / (seg / 3600.0)
            max_kmh = max(max_kmh, kmh)
            if kmh > limite:
                seq += 1; maior_seq = max(maior_seq, seq)
            else:
                seq = 0
    media = distancia / (duracao_s / 3600.0) if duracao_s > 0 else 0.0
    return maior_seq >= 3 or media > limite

def rota(passo, pontos, intervalo_s):
    return [(-1.935 + i*passo, -50.815, i*intervalo_s*1000) for i in range(pontos)]

def total(r):
    return sum(distancia_km(a, b) for a, b in zip(r, r[1:]))

casos = []
r = rota(0.002, 10, 60); casos.append(("bike normal ~13km/h nao trapaceia", not avaliar("BIKE", r, total(r), 540)))
r = rota(0.008, 8, 30);  casos.append(("bike de carro ~107km/h trapaceia", avaliar("BIKE", r, total(r), 210)))
r = rota(0.001, 10, 60); casos.append(("corrida normal nao trapaceia", not avaliar("CORRIDA", r, total(r), 540)))
r = rota(0.004, 10, 60); casos.append(("corrida de moto ~27km/h... media no limite", avaliar("CAMINHADA", r, total(r), 540)))
casos.append(("haversine 1 grau lon no equador ~111,19km", abs(distancia_km((0,0,0),(0,1,60000)) - 111.19) < 0.5))
# pico isolado de GPS nao pune: 1 trecho rapido no meio de bike normal
r = rota(0.002, 10, 60); r[5] = (r[5][0] + 0.01, r[5][1], r[5][2])
casos.append(("pico isolado de GPS nao pune", not avaliar("BIKE", r, total(r), 540)))

falhas = 0
for nome, ok in casos:
    print(("OK  " if ok else "FALHOU ") + nome)
    falhas += 0 if ok else 1
print(f"\n{len(casos)-falhas}/{len(casos)} testes passaram")
raise SystemExit(1 if falhas else 0)
