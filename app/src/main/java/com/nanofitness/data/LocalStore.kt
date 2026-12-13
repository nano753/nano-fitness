package com.nanofitness.data

import android.content.Context
import com.nanofitness.model.Anuncio
import com.nanofitness.model.Comentario
import com.nanofitness.model.ConfigRanking
import com.nanofitness.model.ConfiguracoesApp
import com.nanofitness.model.Denuncia
import com.nanofitness.model.Desafio
import com.nanofitness.model.Grupo
import com.nanofitness.model.Mensagem
import com.nanofitness.model.Modalidade
import com.nanofitness.model.PontoRota
import com.nanofitness.model.StatusDenuncia
import com.nanofitness.model.StatusDesafio
import com.nanofitness.model.TipoIncentivo
import com.nanofitness.model.Treino
import com.nanofitness.model.Usuario
import org.json.JSONArray
import org.json.JSONObject

data class EstadoApp(
    val usuarios: List<Usuario> = emptyList(),
    val treinos: List<Treino> = emptyList(),
    val anuncios: List<Anuncio> = emptyList(),
    val mensagens: List<Mensagem> = emptyList(),
    val grupos: List<Grupo> = emptyList(),
    val desafios: List<Desafio> = emptyList(),
    val denuncias: List<Denuncia> = emptyList(),
    val configRanking: ConfigRanking = ConfigRanking(),
    val configuracoes: ConfiguracoesApp = ConfiguracoesApp(),
    val sessaoUsuarioId: String? = null,
    val permissoesVistas: Boolean = false
)

/**
 * Modo local funcional: tudo fica salvo no aparelho (SharedPreferences + JSON),
 * sem precisar de chave nenhuma. Quando o Firebase for ligado, a sincronização
 * (FirebaseSync) envia o que estiver marcado como sincronizado=false.
 * Dados antigos (v1) são lidos com valores padrão para os campos novos.
 */
class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("nanofitness_local", Context.MODE_PRIVATE)

    fun carregar(): EstadoApp {
        val texto = prefs.getString(CHAVE, null) ?: return semear()
        return try {
            deJson(JSONObject(texto))
        } catch (e: Exception) {
            semear()
        }
    }

    fun salvar(estado: EstadoApp) {
        prefs.edit().putString(CHAVE, paraJson(estado).toString()).apply()
    }

    // ---------- dados de exemplo (Portel) para o feed não nascer vazio ----------
    private fun semear(): EstadoApp {
        val agora = System.currentTimeMillis()
        val dia = 24L * 60 * 60 * 1000
        val nano = Usuario(
            nome = "Nano", usuario = "nano", isAdmin = true,
            bio = "Criador do NANO FITNESS 📍 Portel/PA"
        )
        val maria = Usuario(
            nome = "Maria Clara", usuario = "mariaclara",
            bio = "Bike na estrada cedo 🚴", seguindoIds = listOf(nano.id)
        )
        val joao = Usuario(
            nome = "João Pedro", usuario = "joaopedro",
            bio = "Corrida na orla 🏃", seguindoIds = listOf(nano.id, maria.id)
        )
        val ana = Usuario(
            nome = "Ana Beatriz", usuario = "anabeatriz",
            bio = "Caminhada todo dia 🚶‍♀️", seguindoIds = listOf(maria.id)
        )
        val nanoSeguindo = nano.copy(seguindoIds = listOf(maria.id, joao.id, ana.id))

        fun rotaExemplo(lat: Double, lon: Double, pontos: Int, passo: Double, inicio: Long): List<PontoRota> =
            (0 until pontos).map { i ->
                PontoRota(lat + i * passo, lon + i * passo * 0.6, inicio + i * 60_000L)
            }

        val grupoBike = Grupo(
            nome = "Turma da Bike de Portel",
            descricao = "Pedal na estrada, todo mundo junto 🚴",
            donoId = maria.id,
            membrosIds = listOf(maria.id, nano.id, joao.id)
        )
        val grupoCorrida = Grupo(
            nome = "Corrida da Orla",
            descricao = "Corrida e caminhada no fim da tarde 🏃",
            donoId = joao.id,
            membrosIds = listOf(joao.id, ana.id, nano.id)
        )

        val treinos = listOf(
            Treino(
                donoId = maria.id, modalidade = Modalidade.BIKE,
                titulo = "Pedal até a estrada cedo 🚴",
                distanciaKm = 40.2, duracaoSegundos = 95 * 60,
                rota = rotaExemplo(-1.935, -50.815, 14, 0.004, agora - dia),
                grupoId = grupoBike.id,
                curtidasIds = listOf(nano.id, joao.id),
                comentarios = listOf(
                    Comentario(autorId = nano.id, autorNome = "Nano", texto = "Que pedal! 💪", criadoEm = agora - dia + 3_600_000)
                ),
                criadoEm = agora - dia, sincronizado = true
            ),
            Treino(
                donoId = joao.id, modalidade = Modalidade.CORRIDA,
                titulo = "Corrida na orla no fim da tarde",
                distanciaKm = 8.4, duracaoSegundos = 44 * 60,
                rota = rotaExemplo(-1.940, -50.820, 10, 0.0012, agora - 2 * dia),
                grupoId = grupoCorrida.id,
                curtidasIds = listOf(maria.id),
                criadoEm = agora - 2 * dia, sincronizado = true
            ),
            Treino(
                donoId = ana.id, modalidade = Modalidade.CAMINHADA,
                titulo = "Caminhada com as amigas",
                distanciaKm = 5.1, duracaoSegundos = 58 * 60,
                rota = rotaExemplo(-1.932, -50.810, 8, 0.0009, agora - 3 * dia),
                criadoEm = agora - 3 * dia, sincronizado = true
            ),
            Treino(
                donoId = maria.id, modalidade = Modalidade.BIKE,
                titulo = "Pedal de domingo com a turma",
                distanciaKm = 32.5, duracaoSegundos = 82 * 60,
                rota = rotaExemplo(-1.936, -50.812, 12, 0.0035, agora - 4 * dia),
                grupoId = grupoBike.id,
                criadoEm = agora - 4 * dia, sincronizado = true
            )
        )

        val estado = EstadoApp(
            usuarios = listOf(nanoSeguindo, maria, joao, ana),
            treinos = treinos,
            anuncios = listOf(
                Anuncio(
                    loja = "Loja de Esporte de Portel",
                    texto = "Tênis e bike com preço especial pra quem treina. Passa lá! 👟🚴"
                )
            ),
            mensagens = listOf(
                Mensagem(
                    remetenteId = maria.id, destinatarioId = nano.id,
                    texto = "Bora pedalar domingo cedo? 🚴", criadoEm = agora - 5 * 3_600_000
                ),
                Mensagem(
                    remetenteId = joao.id, destinatarioId = nano.id,
                    texto = "Te desafio essa semana, quem fizer mais km ganha 😎",
                    criadoEm = agora - 2 * 3_600_000
                )
            ),
            grupos = listOf(grupoBike, grupoCorrida),
            desafios = listOf(
                Desafio(
                    desafianteId = joao.id, desafiadoId = nano.id,
                    titulo = "Quem faz mais km na semana",
                    metaKm = 30.0, dias = 7,
                    criadoEm = agora - 2 * 3_600_000
                )
            ),
            configRanking = ConfigRanking()
        )
        salvar(estado)
        return estado
    }

    // ---------- JSON ----------
    private fun paraJson(e: EstadoApp): JSONObject = JSONObject().apply {
        put("sessaoUsuarioId", e.sessaoUsuarioId ?: JSONObject.NULL)
        put("permissoesVistas", e.permissoesVistas)
        put("usuarios", JSONArray().apply {
            e.usuarios.forEach { u ->
                put(JSONObject().apply {
                    put("id", u.id); put("nome", u.nome); put("usuario", u.usuario)
                    put("telefone", u.telefone); put("dataNascimento", u.dataNascimento)
                    put("cidade", u.cidade); put("email", u.email); put("bio", u.bio)
                    put("fotoUri", u.fotoUri ?: JSONObject.NULL)
                    put("isAdmin", u.isAdmin); put("banido", u.banido)
                    put("loginGoogle", u.loginGoogle); put("perfilCompleto", u.perfilCompleto)
                    put("seguindoIds", JSONArray(u.seguindoIds))
                    put("criadoEm", u.criadoEm)
                })
            }
        })
        put("treinos", JSONArray().apply {
            e.treinos.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("donoId", t.donoId)
                    put("modalidade", t.modalidade.name); put("titulo", t.titulo)
                    put("distanciaKm", t.distanciaKm); put("duracaoSegundos", t.duracaoSegundos)
                    put("fotoUri", t.fotoUri ?: JSONObject.NULL); put("cidade", t.cidade)
                    put("grupoId", t.grupoId ?: JSONObject.NULL)
                    put("criadoEm", t.criadoEm)
                    put("curtidasIds", JSONArray(t.curtidasIds))
                    put("sinalizadoTrapaca", t.sinalizadoTrapaca)
                    put("motivoSinalizacao", t.motivoSinalizacao ?: JSONObject.NULL)
                    put("removidoPeloAdmin", t.removidoPeloAdmin)
                    put("sincronizado", t.sincronizado)
                    put("rota", JSONArray().apply {
                        t.rota.forEach { p ->
                            put(JSONObject().apply {
                                put("lat", p.latitude); put("lon", p.longitude)
                                put("tempoMs", p.tempoMs); put("velocidadeKmh", p.velocidadeKmh)
                            })
                        }
                    })
                    put("comentarios", JSONArray().apply {
                        t.comentarios.forEach { c ->
                            put(JSONObject().apply {
                                put("id", c.id); put("autorId", c.autorId)
                                put("autorNome", c.autorNome); put("texto", c.texto)
                                put("criadoEm", c.criadoEm)
                            })
                        }
                    })
                })
            }
        })
        put("anuncios", JSONArray().apply {
            e.anuncios.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id); put("loja", a.loja); put("texto", a.texto)
                    put("cidade", a.cidade); put("imagemUri", a.imagemUri ?: JSONObject.NULL)
                    put("link", a.link); put("ativo", a.ativo); put("criadoEm", a.criadoEm)
                })
            }
        })
        put("mensagens", JSONArray().apply {
            e.mensagens.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("remetenteId", m.remetenteId)
                    put("destinatarioId", m.destinatarioId); put("texto", m.texto)
                    put("lida", m.lida); put("criadoEm", m.criadoEm)
                })
            }
        })
        put("grupos", JSONArray().apply {
            e.grupos.forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id); put("nome", g.nome); put("descricao", g.descricao)
                    put("cidade", g.cidade); put("donoId", g.donoId)
                    put("membrosIds", JSONArray(g.membrosIds)); put("criadoEm", g.criadoEm)
                })
            }
        })
        put("desafios", JSONArray().apply {
            e.desafios.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("desafianteId", d.desafianteId)
                    put("desafiadoId", d.desafiadoId); put("titulo", d.titulo)
                    put("metaKm", d.metaKm); put("dias", d.dias)
                    put("status", d.status.name); put("criadoEm", d.criadoEm)
                    put("inicioEm", d.inicioEm ?: JSONObject.NULL)
                })
            }
        })
        put("denuncias", JSONArray().apply {
            e.denuncias.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("treinoId", d.treinoId)
                    put("denuncianteId", d.denuncianteId); put("motivo", d.motivo)
                    put("status", d.status.name); put("criadoEm", d.criadoEm)
                })
            }
        })
        put("configRanking", JSONObject().apply {
            val c = e.configRanking
            put("cidade", c.cidade); put("tipoIncentivo", c.tipoIncentivo.name)
            put("premio", c.premio); put("patrocinador", c.patrocinador)
            put("descricao", c.descricao); put("bannerTexto", c.bannerTexto)
            put("bannerImagemUri", c.bannerImagemUri ?: JSONObject.NULL)
            put("ativo", c.ativo)
        })
        put("configuracoes", JSONObject().apply {
            val c = e.configuracoes
            put("anuncioACadaTreinos", c.anuncioACadaTreinos)
            put("rankingAtivo", c.rankingAtivo)
            put("cadastroAberto", c.cadastroAberto)
            put("mensagemBoasVindas", c.mensagemBoasVindas)
        })
    }

    private fun JSONArray.textos(): List<String> =
        (0 until length()).map { getString(it) }

    private fun JSONObject.textoOuNulo(chave: String): String? =
        if (isNull(chave)) null else optString(chave).ifBlank { null }

    private fun JSONObject.longOuNulo(chave: String): Long? =
        if (isNull(chave) || !has(chave)) null else optLong(chave).takeIf { it > 0 }

    private fun deJson(o: JSONObject): EstadoApp {
        val usuarios = mutableListOf<Usuario>()
        o.optJSONArray("usuarios")?.let { arr ->
            for (i in 0 until arr.length()) {
                val u = arr.getJSONObject(i)
                usuarios += Usuario(
                    id = u.getString("id"), nome = u.getString("nome"),
                    usuario = u.getString("usuario"),
                    telefone = u.optString("telefone", ""),
                    dataNascimento = u.optString("dataNascimento", ""),
                    cidade = u.optString("cidade", "Portel/PA"),
                    email = u.optString("email", ""), bio = u.optString("bio", ""),
                    fotoUri = u.textoOuNulo("fotoUri"),
                    isAdmin = u.optBoolean("isAdmin"), banido = u.optBoolean("banido"),
                    loginGoogle = u.optBoolean("loginGoogle"),
                    perfilCompleto = u.optBoolean("perfilCompleto", true),
                    seguindoIds = u.optJSONArray("seguindoIds")?.textos() ?: emptyList(),
                    criadoEm = u.optLong("criadoEm")
                )
            }
        }
        val treinos = mutableListOf<Treino>()
        o.optJSONArray("treinos")?.let { arr ->
            for (i in 0 until arr.length()) {
                val t = arr.getJSONObject(i)
                val rota = mutableListOf<PontoRota>()
                t.optJSONArray("rota")?.let { r ->
                    for (j in 0 until r.length()) {
                        val p = r.getJSONObject(j)
                        rota += PontoRota(
                            p.getDouble("lat"), p.getDouble("lon"),
                            p.optLong("tempoMs"), p.optDouble("velocidadeKmh", 0.0)
                        )
                    }
                }
                val comentarios = mutableListOf<Comentario>()
                t.optJSONArray("comentarios")?.let { c ->
                    for (j in 0 until c.length()) {
                        val cm = c.getJSONObject(j)
                        comentarios += Comentario(
                            cm.getString("id"), cm.getString("autorId"),
                            cm.getString("autorNome"), cm.getString("texto"),
                            cm.optLong("criadoEm")
                        )
                    }
                }
                treinos += Treino(
                    id = t.getString("id"), donoId = t.getString("donoId"),
                    modalidade = Modalidade.deNome(t.optString("modalidade")),
                    titulo = t.optString("titulo"),
                    distanciaKm = t.optDouble("distanciaKm"),
                    duracaoSegundos = t.optLong("duracaoSegundos"),
                    rota = rota, fotoUri = t.textoOuNulo("fotoUri"),
                    cidade = t.optString("cidade", "Portel/PA"),
                    grupoId = t.textoOuNulo("grupoId"),
                    criadoEm = t.optLong("criadoEm"),
                    curtidasIds = t.optJSONArray("curtidasIds")?.textos() ?: emptyList(),
                    comentarios = comentarios,
                    sinalizadoTrapaca = t.optBoolean("sinalizadoTrapaca"),
                    motivoSinalizacao = t.textoOuNulo("motivoSinalizacao"),
                    removidoPeloAdmin = t.optBoolean("removidoPeloAdmin"),
                    sincronizado = t.optBoolean("sincronizado")
                )
            }
        }
        val anuncios = mutableListOf<Anuncio>()
        o.optJSONArray("anuncios")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                anuncios += Anuncio(
                    id = a.getString("id"), loja = a.getString("loja"),
                    texto = a.getString("texto"),
                    cidade = a.optString("cidade", "Portel/PA"),
                    imagemUri = a.textoOuNulo("imagemUri"),
                    link = a.optString("link", ""),
                    ativo = a.optBoolean("ativo", true),
                    criadoEm = a.optLong("criadoEm")
                )
            }
        }
        val mensagens = mutableListOf<Mensagem>()
        o.optJSONArray("mensagens")?.let { arr ->
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                mensagens += Mensagem(
                    id = m.getString("id"), remetenteId = m.getString("remetenteId"),
                    destinatarioId = m.getString("destinatarioId"),
                    texto = m.getString("texto"), lida = m.optBoolean("lida"),
                    criadoEm = m.optLong("criadoEm")
                )
            }
        }
        val grupos = mutableListOf<Grupo>()
        o.optJSONArray("grupos")?.let { arr ->
            for (i in 0 until arr.length()) {
                val g = arr.getJSONObject(i)
                grupos += Grupo(
                    id = g.getString("id"), nome = g.getString("nome"),
                    descricao = g.optString("descricao", ""),
                    cidade = g.optString("cidade", "Portel/PA"),
                    donoId = g.getString("donoId"),
                    membrosIds = g.optJSONArray("membrosIds")?.textos() ?: emptyList(),
                    criadoEm = g.optLong("criadoEm")
                )
            }
        }
        val desafios = mutableListOf<Desafio>()
        o.optJSONArray("desafios")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                desafios += Desafio(
                    id = d.getString("id"), desafianteId = d.getString("desafianteId"),
                    desafiadoId = d.getString("desafiadoId"),
                    titulo = d.optString("titulo"), metaKm = d.optDouble("metaKm"),
                    dias = d.optInt("dias", 7),
                    status = StatusDesafio.deNome(d.optString("status")),
                    criadoEm = d.optLong("criadoEm"), inicioEm = d.longOuNulo("inicioEm")
                )
            }
        }
        val denuncias = mutableListOf<Denuncia>()
        o.optJSONArray("denuncias")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                denuncias += Denuncia(
                    id = d.getString("id"), treinoId = d.getString("treinoId"),
                    denuncianteId = d.getString("denuncianteId"),
                    motivo = d.optString("motivo"),
                    status = StatusDenuncia.deNome(d.optString("status")),
                    criadoEm = d.optLong("criadoEm")
                )
            }
        }
        val cfg = o.optJSONObject("configRanking")
        val conf = o.optJSONObject("configuracoes")
        return EstadoApp(
            usuarios = usuarios,
            treinos = treinos,
            anuncios = anuncios,
            mensagens = mensagens,
            grupos = grupos,
            desafios = desafios,
            denuncias = denuncias,
            configRanking = if (cfg == null) ConfigRanking() else ConfigRanking(
                cidade = cfg.optString("cidade", "Portel/PA"),
                tipoIncentivo = TipoIncentivo.deNome(cfg.optString("tipoIncentivo")),
                premio = cfg.optString("premio", "R$ 50,00"),
                patrocinador = cfg.optString("patrocinador", ""),
                descricao = cfg.optString("descricao", ""),
                bannerTexto = cfg.optString("bannerTexto", "Ranking da semana valendo incentivo!"),
                bannerImagemUri = cfg.textoOuNulo("bannerImagemUri"),
                ativo = cfg.optBoolean("ativo", true)
            ),
            configuracoes = if (conf == null) ConfiguracoesApp() else ConfiguracoesApp(
                anuncioACadaTreinos = conf.optInt("anuncioACadaTreinos", 3).coerceIn(0, 20),
                rankingAtivo = conf.optBoolean("rankingAtivo", true),
                cadastroAberto = conf.optBoolean("cadastroAberto", true),
                mensagemBoasVindas = conf.optString(
                    "mensagemBoasVindas",
                    "Corre, pedala, posta e disputa o ranking da tua cidade 🏃🚴"
                )
            ),
            sessaoUsuarioId = o.textoOuNulo("sessaoUsuarioId"),
            permissoesVistas = o.optBoolean("permissoesVistas")
        )
    }

    companion object {
        private const val CHAVE = "estado_v1"
    }
}
