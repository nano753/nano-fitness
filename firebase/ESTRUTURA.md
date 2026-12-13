# Estrutura de dados planejada no Firebase (Firestore)

Coleções (tudo separado da LEZON e do NANO WIFI — projeto Firebase novo).
O aplicativo e o painel web (`painel-web/`) leem as mesmas coleções.

- `usuarios/{uid}`: nome, usuario (@), telefone, dataNascimento, cidade,
  email, bio, fotoUri, isAdmin, banido, loginGoogle, perfilCompleto,
  seguindoIds[], criadoEm
- `treinos/{treinoId}`: donoId, modalidade (CAMINHADA/CORRIDA/BIKE), titulo,
  distanciaKm, duracaoSegundos, cidade, grupoId, criadoEm, curtidasIds[],
  comentarios[] (id, autorId, autorNome, texto, criadoEm),
  rota[] (lat, lon, tempoMs, velocidadeKmh),
  sinalizadoTrapaca, motivoSinalizacao, removidoPeloAdmin, fotoUrl (Storage)
- `mensagens/{mensagemId}`: remetenteId, destinatarioId, texto, lida, criadoEm
- `grupos/{grupoId}`: nome, descricao, cidade, donoId, membrosIds[], criadoEm
- `desafios/{desafioId}`: desafianteId, desafiadoId, titulo, metaKm, dias,
  status (PENDENTE/ACEITO/RECUSADO/ENCERRADO), criadoEm, inicioEm
- `denuncias/{denunciaId}`: treinoId, denuncianteId, motivo,
  status (ABERTA/RESOLVIDA/DESCARTADA), criadoEm
- `anuncios/{anuncioId}`: loja, texto, cidade, imagemUri, link, ativo, criadoEm
- `configRanking/principal`: cidade, tipoIncentivo
  (DINHEIRO/PRODUTO/PATROCINIO), premio, patrocinador, descricao,
  bannerTexto, bannerImagemUri, ativo
- `configuracoes/principal`: anuncioACadaTreinos, rankingAtivo,
  cadastroAberto, mensagemBoasVindas
- `administradores/{uid}`: documento vazio criado no console para liberar
  o admin no aplicativo e no painel web

Storage:
- `fotos_treinos/{uid}/{treinoId}.jpg`: foto do final do treino

Authentication:
- E-mail e senha (ativar no console em Authentication > Sign-in method)
- Google (ativar no mesmo lugar; copiar o "ID do cliente da Web" para
  `app/src/main/res/values/strings.xml` em `google_web_client_id` e
  cadastrar o SHA-1 do aplicativo no projeto)
- Ao entrar com Google, a pessoa escolhe o @usuário dela e completa
  telefone e data de nascimento na tela de completar perfil.
