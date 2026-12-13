#!/usr/bin/env python3
"""Espelho em Python das regras de Regras.kt (ranking, medalhas, validação).
Rode: python3 testes/testar_regras.py
"""
import re
import time
import unicodedata

DIA = 24 * 60 * 60 * 1000
AGORA = int(time.time() * 1000)


def ranking(usuarios, treinos, cidade=None, grupo_id=None):
    banidos = {u["id"] for u in usuarios if u.get("banido")}
    desde = AGORA - 7 * DIA
    soma = {}
    for t in treinos:
        if t["criadoEm"] < desde or t.get("sinalizadoTrapaca") or t.get("removidoPeloAdmin"):
            continue
        if t["donoId"] in banidos:
            continue
        if cidade and t["cidade"].lower() != cidade.lower():
            continue
        if grupo_id and t.get("grupoId") != grupo_id:
            continue
        soma[t["donoId"]] = soma.get(t["donoId"], 0) + t["distanciaKm"]
    por_id = {u["id"]: u for u in usuarios}
    return sorted(
        [(por_id[i], km) for i, km in soma.items() if i in por_id],
        key=lambda x: -x[1],
    )


def usuario_valido(u):
    return re.fullmatch(r"[a-z0-9._]{3,20}", u.strip().lstrip("@").lower()) is not None


def telefone_valido(t):
    return 10 <= len(re.sub(r"\D", "", t)) <= 13


def sugerir_usuario(base):
    sem_acento = "".join(
        c for c in unicodedata.normalize("NFD", base)
        if unicodedata.category(c) != "Mn"
    )
    limpo = re.sub(r"[^a-z0-9._]", "", sem_acento.lower().split("@")[0]).strip("._")[:20]
    return limpo if len(limpo) >= 3 else "atleta" + limpo


usuarios = [
    {"id": "nano", "nome": "Nano", "usuario": "nano", "cidade": "Portel/PA"},
    {"id": "maria", "nome": "Maria", "usuario": "mariaclara", "cidade": "Portel/PA"},
    {"id": "joao", "nome": "João", "usuario": "joaopedro", "cidade": "Breves/PA"},
    {"id": "trapaceiro", "nome": "Esperto", "usuario": "esperto", "cidade": "Portel/PA", "banido": True},
]
treinos = [
    {"donoId": "maria", "distanciaKm": 40.2, "cidade": "Portel/PA", "grupoId": "g1", "criadoEm": AGORA - DIA},
    {"donoId": "nano", "distanciaKm": 10.0, "cidade": "Portel/PA", "grupoId": "g1", "criadoEm": AGORA - DIA},
    {"donoId": "joao", "distanciaKm": 50.0, "cidade": "Breves/PA", "grupoId": None, "criadoEm": AGORA - DIA},
    {"donoId": "maria", "distanciaKm": 99.0, "cidade": "Portel/PA", "grupoId": None,
     "criadoEm": AGORA - DIA, "sinalizadoTrapaca": True},
    {"donoId": "trapaceiro", "distanciaKm": 80.0, "cidade": "Portel/PA", "grupoId": None, "criadoEm": AGORA - DIA},
    {"donoId": "nano", "distanciaKm": 30.0, "cidade": "Portel/PA", "grupoId": None, "criadoEm": AGORA - 10 * DIA},
]

casos = []
municipal = ranking(usuarios, treinos, cidade="Portel/PA")
casos.append(("ranking municipal: Maria vence em Portel", municipal[0][0]["id"] == "maria"))
casos.append(("ranking municipal: trapaça não conta", abs(municipal[0][1] - 40.2) < 0.01))
casos.append(("ranking municipal: banido fora", all(u["id"] != "trapaceiro" for u, _ in municipal)))
casos.append(("ranking municipal: treino velho fora", dict((u["id"], km) for u, km in municipal)["nano"] == 10.0))

global_ = ranking(usuarios, treinos)
casos.append(("ranking global: João (Breves) vence no Brasil", global_[0][0]["id"] == "joao"))

grupo = ranking(usuarios, treinos, grupo_id="g1")
casos.append(("ranking do grupo: só treinos do grupo", [u["id"] for u, _ in grupo] == ["maria", "nano"]))

casos.append(("@ válido simples", usuario_valido("nano")))
casos.append(("@ com ponto e número", usuario_valido("maria.clara2")))
casos.append(("@ com espaço inválido", not usuario_valido("maria clara")))
casos.append(("@ curto demais inválido", not usuario_valido("ab")))
casos.append(("telefone com DDD válido", telefone_valido("(91) 99999-9999")))
casos.append(("telefone curto inválido", not telefone_valido("9999-9999")))
casos.append(("sugestão de @ do e-mail", sugerir_usuario("Maria.Clara@gmail.com") == "maria.clara"))
casos.append(("sugestão de @ sem acento", sugerir_usuario("João Pedro") == "joaopedro"))

falhas = 0
for nome, ok in casos:
    print(("OK  " if ok else "FALHOU ") + nome)
    falhas += 0 if ok else 1
print(f"\n{len(casos)-falhas}/{len(casos)} testes passaram")
raise SystemExit(1 if falhas else 0)
