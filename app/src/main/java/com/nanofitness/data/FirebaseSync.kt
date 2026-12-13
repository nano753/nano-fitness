package com.nanofitness.data

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.nanofitness.model.Anuncio
import com.nanofitness.model.ConfigRanking
import com.nanofitness.model.Denuncia
import com.nanofitness.model.Desafio
import com.nanofitness.model.Grupo
import com.nanofitness.model.Mensagem
import com.nanofitness.model.Treino
import com.nanofitness.model.Usuario
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Dados que voltam do login com Google, antes de completar o perfil. */
data class PerfilGoogle(
    val uid: String,
    val nome: String,
    val email: String,
    val fotoUri: String?
)

/**
 * Camada Firebase: Auth (e-mail/senha e Google) + Firestore + Storage.
 *
 * SEM o arquivo google-services.json o Firebase não inicializa e o app roda
 * 100% em modo local (LocalStore). Nada quebra.
 *
 * Para ligar de verdade:
 * 1. Criar projeto no Firebase Console (conta NOVA, separada da LEZON).
 * 2. Adicionar app Android com package com.nanofitness.app e baixar google-services.json.
 * 3. Colocar google-services.json dentro da pasta app/.
 * 4. Descomentar o plugin google-services em app/build.gradle.kts.
 * 5. Ativar Authentication (E-mail/senha E Google), Firestore e Storage.
 * 6. Para o login Google: no console, Authentication > Sign-in method > Google,
 *    copiar o "ID do cliente da Web" e colar em res/values/strings.xml
 *    (google_web_client_id). Também cadastrar o SHA-1 do app no projeto.
 * 7. Publicar as regras de firebase/firestore.rules e firebase/storage.rules.
 */
object FirebaseSync {

    fun disponivel(context: Context): Boolean = try {
        FirebaseApp.getApps(context).isNotEmpty()
    } catch (e: Exception) {
        false
    }

    private fun webClientId(context: Context): String {
        val id = context.resources.getIdentifier(
            "google_web_client_id", "string", context.packageName
        )
        return if (id == 0) "" else context.getString(id).trim()
    }

    fun googlePronto(context: Context): Boolean =
        disponivel(context) && webClientId(context).isNotBlank()

    /**
     * Login com Google (Credential Manager + Firebase Auth).
     * Ao voltar, o app mostra a tela de completar perfil: a pessoa escolhe
     * o @usuário dela e preenche telefone e data de nascimento.
     * Nada de usuário aleatório.
     */
    fun entrarComGoogle(
        context: Context,
        aoSucesso: (PerfilGoogle) -> Unit,
        aoErro: (String) -> Unit
    ) {
        if (!disponivel(context)) {
            aoErro("Login com Google ainda não foi ligado.")
            return
        }
        val clientId = webClientId(context)
        if (clientId.isBlank()) {
            aoErro("Login com Google ainda não foi ligado.")
            return
        }
        val activity = context as? Activity
        if (activity == null) {
            aoErro("Não foi possível abrir a tela do Google.")
            return
        }
        val opcao = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        val pedido = GetCredentialRequest.Builder()
            .addCredentialOption(opcao)
            .build()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val resultado = CredentialManager.create(activity).getCredential(activity, pedido)
                val credencial = resultado.credential
                if (credencial is CustomCredential &&
                    credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val google = GoogleIdTokenCredential.createFrom(credencial.data)
                    val authCredential = GoogleAuthProvider.getCredential(google.idToken, null)
                    FirebaseAuth.getInstance().signInWithCredential(authCredential)
                        .addOnSuccessListener { auth ->
                            val user = auth.user
                            aoSucesso(
                                PerfilGoogle(
                                    uid = user?.uid ?: google.id,
                                    nome = user?.displayName ?: google.displayName ?: "",
                                    email = user?.email ?: google.id,
                                    fotoUri = user?.photoUrl?.toString()
                                        ?: google.profilePictureUri?.toString()
                                )
                            )
                        }
                        .addOnFailureListener { e ->
                            aoErro(e.message ?: "Não foi possível entrar com o Google.")
                        }
                } else {
                    aoErro("Conta Google não reconhecida.")
                }
            } catch (e: Exception) {
                aoErro(e.message ?: "Entrada com Google cancelada.")
            }
        }
    }

    private fun mapaUsuario(u: Usuario): Map<String, Any?> = mapOf(
        "nome" to u.nome,
        "usuario" to u.usuario,
        "telefone" to u.telefone,
        "dataNascimento" to u.dataNascimento,
        "cidade" to u.cidade,
        "email" to u.email,
        "bio" to u.bio,
        "fotoUri" to u.fotoUri,
        "isAdmin" to u.isAdmin,
        "banido" to u.banido,
        "loginGoogle" to u.loginGoogle,
        "perfilCompleto" to u.perfilCompleto,
        "seguindoIds" to u.seguindoIds,
        "criadoEm" to u.criadoEm
    )

    /** Cria conta no Firebase Auth e salva o perfil em usuarios/{uid}. */
    fun cadastrar(context: Context, usuario: Usuario, senha: String, aoTerminar: (Boolean, String?) -> Unit) {
        if (!disponivel(context)) {
            aoTerminar(false, "Firebase ainda não configurado (modo local).")
            return
        }
        FirebaseAuth.getInstance()
            .createUserWithEmailAndPassword(usuario.email, senha)
            .addOnSuccessListener { resultado ->
                val uid = resultado.user?.uid ?: usuario.id
                FirebaseFirestore.getInstance().collection("usuarios").document(uid)
                    .set(mapaUsuario(usuario))
                    .addOnSuccessListener { aoTerminar(true, null) }
                    .addOnFailureListener { e -> aoTerminar(false, e.message) }
            }
            .addOnFailureListener { e -> aoTerminar(false, e.message) }
    }

    /** Salva/atualiza o perfil (usado também depois do login com Google). */
    fun salvarPerfil(context: Context, usuario: Usuario, aoTerminar: (Boolean) -> Unit = {}) {
        if (!disponivel(context)) {
            aoTerminar(false)
            return
        }
        FirebaseFirestore.getInstance().collection("usuarios").document(usuario.id)
            .set(mapaUsuario(usuario))
            .addOnSuccessListener { aoTerminar(true) }
            .addOnFailureListener { aoTerminar(false) }
    }

    private fun salvarDoc(
        context: Context,
        colecao: String,
        id: String,
        dados: Map<String, Any?>,
        aoTerminar: (Boolean) -> Unit = {}
    ) {
        if (!disponivel(context)) {
            aoTerminar(false)
            return
        }
        FirebaseFirestore.getInstance().collection(colecao).document(id)
            .set(dados)
            .addOnSuccessListener { aoTerminar(true) }
            .addOnFailureListener { aoTerminar(false) }
    }

    fun enviarMensagem(context: Context, m: Mensagem, aoTerminar: (Boolean) -> Unit = {}) =
        salvarDoc(
            context, "mensagens", m.id,
            mapOf(
                "remetenteId" to m.remetenteId, "destinatarioId" to m.destinatarioId,
                "texto" to m.texto, "lida" to m.lida, "criadoEm" to m.criadoEm
            ), aoTerminar
        )

    fun salvarGrupo(context: Context, g: Grupo, aoTerminar: (Boolean) -> Unit = {}) =
        salvarDoc(
            context, "grupos", g.id,
            mapOf(
                "nome" to g.nome, "descricao" to g.descricao, "cidade" to g.cidade,
                "donoId" to g.donoId, "membrosIds" to g.membrosIds, "criadoEm" to g.criadoEm
            ), aoTerminar
        )

    fun salvarDesafio(context: Context, d: Desafio, aoTerminar: (Boolean) -> Unit = {}) =
        salvarDoc(
            context, "desafios", d.id,
            mapOf(
                "desafianteId" to d.desafianteId, "desafiadoId" to d.desafiadoId,
                "titulo" to d.titulo, "metaKm" to d.metaKm, "dias" to d.dias,
                "status" to d.status.name, "criadoEm" to d.criadoEm, "inicioEm" to d.inicioEm
            ), aoTerminar
        )

    fun enviarDenuncia(context: Context, d: Denuncia, aoTerminar: (Boolean) -> Unit = {}) =
        salvarDoc(
            context, "denuncias", d.id,
            mapOf(
                "treinoId" to d.treinoId, "denuncianteId" to d.denuncianteId,
                "motivo" to d.motivo, "status" to d.status.name, "criadoEm" to d.criadoEm
            ), aoTerminar
        )

    fun salvarAnuncio(context: Context, a: Anuncio, aoTerminar: (Boolean) -> Unit = {}) =
        salvarDoc(
            context, "anuncios", a.id,
            mapOf(
                "loja" to a.loja, "texto" to a.texto, "cidade" to a.cidade,
                "imagemUri" to a.imagemUri, "link" to a.link, "ativo" to a.ativo,
                "criadoEm" to a.criadoEm
            ), aoTerminar
        )

    fun salvarIncentivo(context: Context, c: ConfigRanking, aoTerminar: (Boolean) -> Unit = {}) =
        salvarDoc(
            context, "configRanking", "principal",
            mapOf(
                "cidade" to c.cidade, "tipoIncentivo" to c.tipoIncentivo.name,
                "premio" to c.premio, "patrocinador" to c.patrocinador,
                "descricao" to c.descricao, "bannerTexto" to c.bannerTexto,
                "bannerImagemUri" to c.bannerImagemUri, "ativo" to c.ativo
            ), aoTerminar
        )

    /**
     * Envia um treino para treinos/{id} no Firestore e a foto para o Storage
     * (fotos_treinos/{donoId}/{treinoId}.jpg). Chamado quando volta a internet,
     * para treinos gravados na estrada sem sinal.
     */
    fun enviarTreino(context: Context, treino: Treino, aoTerminar: (Boolean) -> Unit) {
        if (!disponivel(context)) {
            aoTerminar(false)
            return
        }
        val dados = mapOf(
            "donoId" to treino.donoId,
            "modalidade" to treino.modalidade.name,
            "titulo" to treino.titulo,
            "distanciaKm" to treino.distanciaKm,
            "duracaoSegundos" to treino.duracaoSegundos,
            "cidade" to treino.cidade,
            "grupoId" to treino.grupoId,
            "criadoEm" to treino.criadoEm,
            "curtidasIds" to treino.curtidasIds,
            "comentarios" to treino.comentarios.map {
                mapOf(
                    "id" to it.id, "autorId" to it.autorId, "autorNome" to it.autorNome,
                    "texto" to it.texto, "criadoEm" to it.criadoEm
                )
            },
            "sinalizadoTrapaca" to treino.sinalizadoTrapaca,
            "motivoSinalizacao" to treino.motivoSinalizacao,
            "removidoPeloAdmin" to treino.removidoPeloAdmin,
            "rota" to treino.rota.map {
                mapOf(
                    "lat" to it.latitude, "lon" to it.longitude,
                    "tempoMs" to it.tempoMs, "velocidadeKmh" to it.velocidadeKmh
                )
            }
        )
        FirebaseFirestore.getInstance().collection("treinos").document(treino.id)
            .set(dados)
            .addOnSuccessListener {
                val foto = treino.fotoUri
                if (foto != null && !foto.startsWith("http")) {
                    FirebaseStorage.getInstance().reference
                        .child("fotos_treinos/${treino.donoId}/${treino.id}.jpg")
                        .putFile(Uri.parse(foto))
                        .addOnCompleteListener { aoTerminar(true) }
                } else {
                    aoTerminar(true)
                }
            }
            .addOnFailureListener { aoTerminar(false) }
    }
}
