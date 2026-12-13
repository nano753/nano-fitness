# NANO FITNESS — corrida, caminhada e bike com rede social 🏃🚴

Aplicativo Android estilo Strava com rede social, feito para começar em
**Portel/PA** e crescer: a pessoa registra o treino (funciona na estrada
sem sinal), bate a foto no final, posta no feed e disputa o **ranking
semanal municipal e global com incentivo** patrocinado por comércio local.

Projeto **totalmente separado** da LEZON e do NANO WIFI: nenhuma conta,
banco ou serviço deles é usado aqui. O backend planejado é um projeto
**Firebase novo**, só do NANO FITNESS.

## O que já funciona (v1, modo local)

- **Permissões na primeira abertura**, explicadas em português claro:
  localização (inclusive com a tela desligada), câmera/fotos e
  notificações. O treino continua gravando em segundo plano, com a tela
  desligada e o celular no bolso.
- **Cadastro completo**: nome, telefone com DDD, @usuário escolhido pela
  pessoa, data de nascimento, cidade, e-mail e senha, com validação de
  cada campo e @ único.
- **Entrar com conta Google** (preparado no Firebase Auth): ao entrar com
  Google, a pessoa cai numa tela para **escolher o @usuário dela** e
  completar telefone e data de nascimento. Nada de usuário aleatório.
- **Registrar treino**: corrida, caminhada ou bike; começar, pausar,
  continuar, terminar; distância, tempo e ritmo/velocidade ao vivo; mapa
  do percurso; **foto no final** (tirar na câmera ou escolher da galeria);
  título; postar também num grupo; km manual se o GPS não gravar; botão
  de ponto de teste para experimentar sem sair de casa.
- **Feed social estilo Instagram**: postar treino, curtir, comentar,
  seguir, **compartilhar o card do treino** (texto + foto, ex.: WhatsApp)
  e **denunciar** treino com motivo.
- **Perfil completo editável**: foto, nome, @, telefone, nascimento,
  cidade e bio; total de km, treinos, **seguidores e seguindo com listas**
  de quem segue quem; perfil dos outros tocando na foto/nome;
  **medalhas e recordes** (primeiro treino, 50/100/500 km, vencedor da
  semana, 100 km no mês etc.).
- **Mensagens entre amigos**: lista de conversas, conversa com envio,
  aviso de mensagem não lida na aba Social.
- **Grupos/turmas**: criar grupo, entrar/sair, membros, treinos do grupo
  e **ranking próprio do grupo** na semana.
- **Desafio direto**: desafiar um amigo com meta em km e prazo
  (3/7/14/30 dias), aceitar/recusar, barra de progresso dos dois lados e
  vencedor no fim do prazo.
- **Ranking semanal municipal + global**: soma os km dos últimos 7 dias,
  vencedor em destaque (🥇 VENCEDOR), banner do incentivo no topo.
- **Anúncio discreto**: card pequeno de loja de esporte no feed, de vez
  em quando (frequência configurável no painel), sem travar a tela.
- **Anti-trapaça**: velocidade impossível para a modalidade (caminhada
  > 12 km/h, corrida > 28 km/h, bike > 60 km/h, em trechos seguidos ou
  na média) sinaliza o treino, tira do ranking sozinho e avisa no feed e
  no painel. Pico isolado de GPS não pune.
- **Telas limpas**: nada de informação técnica para o usuário (sem
  "mapa offline", sem nome de serviço). Isso se explica no anúncio do
  aplicativo, não dentro dele.
- **Salvo no aparelho**: tudo funciona sem chave nenhuma; quando o
  Firebase estiver ligado, treinos, mensagens, grupos, desafios,
  denúncias, incentivo e anúncios sincronizam para as coleções.

Dados de exemplo de Portel já vêm no feed para não nascer vazio
(inclusive uma conversa, dois grupos, um desafio e o Nano como admin).

## Painel do administrador (no aplicativo)

Aba **Painel**, só para admin, organizado em seções:

- **Resumo**: totais de usuários, treinos, km, treinos na semana,
  curtidas, comentários, denúncias abertas, treinos sinalizados, grupos,
  desafios, mensagens, banidos e vencedores municipal/global.
- **Usuários**: buscar, ver contato/nascimento/km/treinos/seguidores,
  **banir/desbanir** e tornar/tirar admin.
- **Treinos**: todos, com remover/restaurar.
- **Denúncias**: resolver, descartar ou remover o treino denunciado.
- **Trapaças**: só os sinalizados, com liberar ("não é trapaça") ou remover.
- **Incentivo**: cadastrar/editar tipo (**dinheiro, produto ou
  patrocínio**), valor, patrocinador, texto e imagem do banner, regras,
  cidade e ligar/desligar.
- **Anúncios**: cadastrar, editar, pausar/ativar e excluir anúncio do feed.
- **Rankings**: municipal, global e de cada grupo.
- **Configurações**: anúncio a cada quantos treinos, ranking ativo,
  cadastro aberto/fechado e mensagem da tela de entrada.

Quem cadastrar o @ `nano` vira admin no modo local. Conta banida não
entra, não aparece no feed nem no ranking.

## Painel web do administrador (no notebook) 🖥️

Na pasta **`painel-web/`** tem o mesmo painel para abrir no navegador do
notebook e ver tudo com calma: login de administrador, resumo com
totais, usuários (banir/admin), treinos, denúncias, trapaças, incentivo,
anúncios, rankings municipal/global/grupos e configurações. Ele lê as
**mesmas coleções do Firebase** do aplicativo.

### Como abrir agora (demonstração)

1. Abre a pasta `painel-web/` e clica duas vezes em **`index.html`**.
2. Ele abre no navegador em **modo demonstração**, com dados de exemplo.
   Qualquer e-mail e senha entram, só para ver como fica. Nada é salvo.

### Como ligar nos dados de verdade

1. No Firebase Console, em **Configurações do projeto > Seus apps**,
   adiciona um **app Web** e copia o objeto `firebaseConfig`.
2. Cola esses valores em **`painel-web/firebase-config.js`**
   (trocando os `"COLE_AQUI"`).
3. Ativa **Authentication > E-mail/senha** e cria tua conta de admin.
4. No Firestore, cria o documento **`administradores/{teu-uid}`** (vazio
   mesmo) para o painel reconhecer que tu é o dono.
5. Publica as regras de `firebase/firestore.rules`.
6. Abre o `index.html` de novo e entra com teu e-mail e senha de admin.

### Como hospedar de graça (para abrir de qualquer lugar)

Qualquer uma dessas opções é gratuita para um painel assim:

- **Firebase Hosting** (mesmo projeto): instala o Firebase CLI, roda
  `firebase init hosting` apontando a pasta pública para `painel-web` e
  depois `firebase deploy`. Gera um link tipo `seu-projeto.web.app`.
- **GitHub Pages**: sobe a pasta `painel-web` num repositório e ativa
  Pages nas configurações do repositório.
- **Netlify Drop**: arrasta a pasta `painel-web` para
  app.netlify.com/drop e recebe o link na hora.

A configuração web do Firebase é pública por natureza; quem protege os
dados são as **regras do Firestore** (só admin altera incentivo, anúncio,
configuração, banimento e moderação). Nunca coloque chave secreta de
servidor no painel nem no aplicativo.

## Estrutura do código

```
app/src/main/java/com/nanofitness/
  MainActivity.kt          entrada do app
  model/Models.kt          Usuario, Treino, Mensagem, Grupo, Desafio,
                           Denuncia, Anuncio, ConfigRanking, ConfiguracoesApp
  data/LocalStore.kt       modo local (salva tudo no aparelho, sem chaves)
  data/FirebaseSync.kt     Firebase Auth (e-mail/senha + Google),
                           Firestore e Storage preparados
  location/TrackingService.kt  gravação do treino em segundo plano
  ui/NanoFitnessApp.kt     navegação, permissões, entrada/cadastro/Google,
                           feed, compartilhar, denunciar
  ui/TreinoRanking.kt      registrar treino, ranking municipal/global
  ui/SocialPerfil.kt       perfil, editar perfil, seguidores/seguindo,
                           medalhas, mensagens, grupos, desafios
  ui/Admin.kt              painel do administrador (9 seções)
  ui/Components.kt         tema escuro verde-limão/laranja, avatar, mapa
  util/GeoAntiTrapaca.kt   distância, anti-trapaça, formatação
  util/Regras.kt           ranking, medalhas, desafios, validação
painel-web/
  index.html               painel web do administrador
  styles.css               visual (mesmo tema do aplicativo)
  app.js                   login, telas e leitura/escrita no Firebase
  firebase-config.js       onde colam as chaves web do Firebase
firebase/
  firestore.rules          regras de segurança do Firestore
  storage.rules            regras das fotos no Storage
  ESTRUTURA.md             coleções e campos planejados
testes/
  testar_logica.py         distância e anti-trapaça (roda sem Android)
  testar_regras.py         ranking municipal/global/grupo e validação
```

## Como importar no Google AI Studio (sem gastar crédito gerando do zero)

1. Suba esta pasta para um repositório **novo** no GitHub
   (ex.: `nano-fitness-app`), separado dos repositórios da LEZON.
2. No Google AI Studio, crie/importe o app Android **a partir desse
   repositório do GitHub** (Import from GitHub), igual foi feito com a LEZON.
3. O código já vem completo: peça só pequenas modificações no chat
   (trocar nome, cores, textos), sem mandar gerar o aplicativo de novo.
4. Alternativa: baixar `nano-fitness-v1.zip`, descompactar e abrir no
   Android Studio, ou subir o ZIP onde a ferramenta aceitar.

## Como ligar o Firebase (contas de verdade + login Google)

O app já roda sem Firebase, em modo local. Para ligar:

1. Crie um projeto **novo** no Firebase Console (conta separada da LEZON).
2. Adicione um app Android com o package **`com.nanofitness.app`**.
3. Baixe o **`google-services.json`** e coloque dentro da pasta **`app/`**
   (é aí que as chaves entram; não vai chave nenhuma no código).
4. Em `app/build.gradle.kts`, descomente a linha do plugin:
   `alias(libs.plugins.google.services)`.
5. No console, ative **Authentication** com **E-mail/senha** e **Google**,
   além de **Firestore Database** e **Storage**.
6. Para o **login com Google** funcionar no celular:
   - cadastre o **SHA-1** do aplicativo no projeto Firebase;
   - copie o **"ID do cliente da Web"** (Authentication > Sign-in method >
     Google) e cole em `app/src/main/res/values/strings.xml`, no texto
     `google_web_client_id`.
7. Cole as regras de `firebase/firestore.rules` e `firebase/storage.rules`
   nas abas de regras de cada serviço.
8. Para você ser admin no Firebase (aplicativo e painel web), crie
   manualmente o documento `administradores/{seu-uid}` no Firestore.
9. Para o painel web, siga a seção do painel web acima
   (`painel-web/firebase-config.js`).
10. Nunca coloque chave secreta de servidor dentro do app ou do painel.
    O `google-services.json` e a configuração web são públicos; a
    proteção vem das regras.

Com isso, cadastro, login Google, perfil, treinos, mensagens, grupos,
desafios, denúncias, incentivo e anúncios passam a salvar no Firestore,
e a foto do treino vai para o Storage. A leitura do feed/ranking direto
do Firestore (para várias pessoas verem o mesmo feed em aparelhos
diferentes) é o próximo passo depois de ligar as chaves.

## Testes

- `python3 testes/testar_logica.py` — distância e anti-trapaça
  (bike normal, bike de carro, corrida, pico isolado de GPS). **6/6.**
- `python3 testes/testar_regras.py` — ranking municipal/global/grupo,
  trapaça e banido fora do ranking, validação de @/telefone e sugestão
  de @ a partir do e-mail. **14/14.**
- `node --check painel-web/app.js` — sintaxe do painel web.
- Testes Kotlin em `app/src/test/java/com/nanofitness/`
  (`AntiTrapacaTest`, `RegrasTest`) rodam no Android Studio / CI com
  `./gradlew test`.

## Avisos honestos

- Incentivo em dinheiro precisa de regra clara para os participantes e
  pagamento combinado com o patrocinador; o app mostra o vencedor, mas
  não paga ninguém sozinho.
- Gravar treino longo gasta bateria: celular carregado na estrada.
- Antes de lançar para o público: conferir nome/domínio/lojas de
  aplicativo e marca (INPI), e criar termos de uso e privacidade
  (inclusive para telefone e data de nascimento do cadastro).
- A primeira compilação de verdade é no Google AI Studio/Android
  Studio/CI: pode aparecer ajuste fino de versão de dependência, e GPS,
  câmera, permissões e login Google precisam de teste no celular.
