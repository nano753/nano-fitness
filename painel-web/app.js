// NANO FITNESS — Painel web do administrador
// Lê os mesmos dados do Firebase do aplicativo (coleções usuarios, treinos,
// denuncias, anuncios, configRanking, grupos, desafios, mensagens).
// Sem chaves em firebase-config.js, roda em modo demonstração com exemplos.

(function () {
  "use strict";

  var config = window.NANO_FITNESS_FIREBASE_CONFIG || {};
  var firebaseLigado = config.apiKey && config.apiKey !== "COLE_AQUI" &&
    config.projectId && config.projectId !== "COLE_AQUI";

  var db = null;
  var auth = null;
  var firestore = null; // módulo carregado dinamicamente
  var authMod = null;

  var dados = null;

  // ---------------- utilidades ----------------
  function $(id) { return document.getElementById(id); }
  function esc(texto) {
    return String(texto == null ? "" : texto)
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
  }
  function km(valor) {
    return (Number(valor) || 0).toFixed(2).replace(".", ",") + " km";
  }
  function duracao(segundos) {
    segundos = Number(segundos) || 0;
    var h = Math.floor(segundos / 3600);
    var m = Math.floor((segundos % 3600) / 60);
    var s = segundos % 60;
    function dois(n) { return (n < 10 ? "0" : "") + n; }
    return h > 0 ? h + ":" + dois(m) + ":" + dois(s) : dois(m) + ":" + dois(s);
  }
  function dataHora(ms) {
    if (!ms) return "—";
    var d = new Date(ms);
    return d.toLocaleDateString("pt-BR") + " " +
      d.toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });
  }
  function aviso(texto) {
    var el = $("aviso");
    el.textContent = texto;
    el.classList.remove("escondido");
    setTimeout(function () { el.classList.add("escondido"); }, 3200);
  }
  function usuarioPorId(id) {
    return (dados.usuarios || []).find(function (u) { return u.id === id; }) || null;
  }
  function nomeUsuario(id) {
    var u = usuarioPorId(id);
    return u ? u.nome + " (@" + u.usuario + ")" : "—";
  }

  // ---------------- dados de demonstração ----------------
  function dadosDemo() {
    var agora = Date.now();
    var dia = 24 * 60 * 60 * 1000;
    return {
      usuarios: [
        { id: "nano", nome: "Nano", usuario: "nano", cidade: "Portel/PA", email: "", telefone: "", dataNascimento: "", isAdmin: true, banido: false, seguindoIds: ["maria", "joao", "ana"], criadoEm: agora - 30 * dia },
        { id: "maria", nome: "Maria Clara", usuario: "mariaclara", cidade: "Portel/PA", email: "", telefone: "", dataNascimento: "", isAdmin: false, banido: false, seguindoIds: ["nano"], criadoEm: agora - 20 * dia },
        { id: "joao", nome: "João Pedro", usuario: "joaopedro", cidade: "Portel/PA", email: "", telefone: "", dataNascimento: "", isAdmin: false, banido: false, seguindoIds: ["nano", "maria"], criadoEm: agora - 18 * dia },
        { id: "ana", nome: "Ana Beatriz", usuario: "anabeatriz", cidade: "Portel/PA", email: "", telefone: "", dataNascimento: "", isAdmin: false, banido: false, seguindoIds: ["maria"], criadoEm: agora - 15 * dia }
      ],
      treinos: [
        { id: "t1", donoId: "maria", modalidade: "BIKE", titulo: "Pedal até a estrada cedo 🚴", distanciaKm: 40.2, duracaoSegundos: 5700, cidade: "Portel/PA", grupoId: "g1", criadoEm: agora - dia, curtidasIds: ["nano", "joao"], comentarios: [{ autorNome: "Nano", texto: "Que pedal! 💪" }], sinalizadoTrapaca: false, motivoSinalizacao: null, removidoPeloAdmin: false },
        { id: "t2", donoId: "joao", modalidade: "CORRIDA", titulo: "Corrida na orla no fim da tarde", distanciaKm: 8.4, duracaoSegundos: 2640, cidade: "Portel/PA", grupoId: "g2", criadoEm: agora - 2 * dia, curtidasIds: ["maria"], comentarios: [], sinalizadoTrapaca: false, motivoSinalizacao: null, removidoPeloAdmin: false },
        { id: "t3", donoId: "ana", modalidade: "CAMINHADA", titulo: "Caminhada com as amigas", distanciaKm: 5.1, duracaoSegundos: 3480, cidade: "Portel/PA", grupoId: null, criadoEm: agora - 3 * dia, curtidasIds: [], comentarios: [], sinalizadoTrapaca: false, motivoSinalizacao: null, removidoPeloAdmin: false },
        { id: "t4", donoId: "joao", modalidade: "BIKE", titulo: "Pedal rapidão (exemplo de trapaça)", distanciaKm: 60, duracaoSegundos: 1800, cidade: "Portel/PA", grupoId: null, criadoEm: agora - 4 * 3600000, curtidasIds: [], comentarios: [], sinalizadoTrapaca: true, motivoSinalizacao: "Velocidade de até 120 km/h em bike (limite 60 km/h). Fora do ranking.", removidoPeloAdmin: false }
      ],
      denuncias: [
        { id: "d1", treinoId: "t4", denuncianteId: "maria", motivo: "Parece trapaça (foi de carro/moto)", status: "ABERTA", criadoEm: agora - 3 * 3600000 }
      ],
      anuncios: [
        { id: "a1", loja: "Loja de Esporte de Portel", texto: "Tênis e bike com preço especial pra quem treina. Passa lá! 👟🚴", cidade: "Portel/PA", imagemUri: null, link: "", ativo: true, criadoEm: agora - 10 * dia }
      ],
      grupos: [
        { id: "g1", nome: "Turma da Bike de Portel", descricao: "Pedal na estrada, todo mundo junto 🚴", cidade: "Portel/PA", donoId: "maria", membrosIds: ["maria", "nano", "joao"], criadoEm: agora - 12 * dia },
        { id: "g2", nome: "Corrida da Orla", descricao: "Corrida e caminhada no fim da tarde 🏃", cidade: "Portel/PA", donoId: "joao", membrosIds: ["joao", "ana", "nano"], criadoEm: agora - 9 * dia }
      ],
      desafios: [
        { id: "des1", desafianteId: "joao", desafiadoId: "nano", titulo: "Quem faz 30,00 km primeiro", metaKm: 30, dias: 7, status: "PENDENTE", criadoEm: agora - 2 * 3600000, inicioEm: null }
      ],
      mensagens: [
        { id: "m1", remetenteId: "maria", destinatarioId: "nano", texto: "Bora pedalar domingo cedo? 🚴", lida: false, criadoEm: agora - 5 * 3600000 }
      ],
      configRanking: {
        cidade: "Portel/PA", tipoIncentivo: "DINHEIRO", premio: "R$ 50,00",
        patrocinador: "Loja de Esporte de Portel",
        descricao: "Quem fizer mais km na semana leva o incentivo.",
        bannerTexto: "Ranking da semana valendo incentivo!",
        bannerImagemUri: null, ativo: true
      },
      configuracoes: {
        anuncioACadaTreinos: 3, rankingAtivo: true, cadastroAberto: true,
        mensagemBoasVindas: "Corre, pedala, posta e disputa o ranking da tua cidade 🏃🚴"
      }
    };
  }

  // ---------------- Firebase ----------------
  function carregarFirebase() {
    var base = "https://www.gstatic.com/firebasejs/11.0.2/";
    return Promise.all([
      import(base + "firebase-app.js"),
      import(base + "firebase-auth.js"),
      import(base + "firebase-firestore.js")
    ]).then(function (mods) {
      var app = mods[0].initializeApp(config);
      authMod = mods[1];
      firestore = mods[2];
      auth = authMod.getAuth(app);
      db = firestore.getFirestore(app);
    });
  }

  function lerColecao(nome) {
    return firestore.getDocs(firestore.collection(db, nome)).then(function (snap) {
      var lista = [];
      snap.forEach(function (doc) {
        var item = doc.data();
        item.id = doc.id;
        lista.push(item);
      });
      return lista;
    });
  }

  function lerDadosFirebase() {
    return Promise.all([
      lerColecao("usuarios"), lerColecao("treinos"), lerColecao("denuncias"),
      lerColecao("anuncios"), lerColecao("grupos"), lerColecao("desafios"),
      lerColecao("mensagens"),
      firestore.getDoc(firestore.doc(db, "configRanking", "principal")),
      firestore.getDoc(firestore.doc(db, "configuracoes", "principal"))
    ]).then(function (r) {
      dados = {
        usuarios: r[0], treinos: r[1], denuncias: r[2], anuncios: r[3],
        grupos: r[4], desafios: r[5], mensagens: r[6],
        configRanking: r[7].exists() ? r[7].data() : dadosDemo().configRanking,
        configuracoes: r[8].exists() ? r[8].data() : dadosDemo().configuracoes
      };
    });
  }

  function salvarDoc(colecao, id, campos) {
    if (!firebaseLigado) return Promise.resolve();
    return firestore.setDoc(
      firestore.doc(db, colecao, id), campos, { merge: true }
    );
  }

  function apagarDoc(colecao, id) {
    if (!firebaseLigado) return Promise.resolve();
    return firestore.deleteDoc(firestore.doc(db, colecao, id));
  }

  // ---------------- regras (iguais ao aplicativo) ----------------
  function ranking(cidade, grupoId) {
    var desde = Date.now() - 7 * 24 * 60 * 60 * 1000;
    var banidos = {};
    dados.usuarios.forEach(function (u) { if (u.banido) banidos[u.id] = true; });
    var soma = {};
    dados.treinos.forEach(function (t) {
      if (t.criadoEm < desde || t.sinalizadoTrapaca || t.removidoPeloAdmin) return;
      if (banidos[t.donoId]) return;
      if (cidade && String(t.cidade || "").toLowerCase() !== cidade.toLowerCase()) return;
      if (grupoId && t.grupoId !== grupoId) return;
      soma[t.donoId] = (soma[t.donoId] || 0) + (Number(t.distanciaKm) || 0);
    });
    return Object.keys(soma)
      .map(function (id) { return { usuario: usuarioPorId(id), km: soma[id] }; })
      .filter(function (x) { return x.usuario; })
      .sort(function (a, b) { return b.km - a.km; });
  }

  function totalKm(usuarioId) {
    return dados.treinos
      .filter(function (t) {
        return t.donoId === usuarioId && !t.sinalizadoTrapaca && !t.removidoPeloAdmin;
      })
      .reduce(function (s, t) { return s + (Number(t.distanciaKm) || 0); }, 0);
  }

  // ---------------- telas ----------------
  function cartaoTotal(emoji, valor, rotulo) {
    return '<div class="card total"><div class="emoji">' + emoji + '</div>' +
      '<div class="valor">' + esc(valor) + '</div>' +
      '<div class="rotulo">' + esc(rotulo) + '</div></div>';
  }

  function renderResumo() {
    var semana = Date.now() - 7 * 24 * 60 * 60 * 1000;
    var total = dados.treinos
      .filter(function (t) { return !t.sinalizadoTrapaca && !t.removidoPeloAdmin; })
      .reduce(function (s, t) { return s + (Number(t.distanciaKm) || 0); }, 0);
    var curtidas = dados.treinos.reduce(function (s, t) {
      return s + ((t.curtidasIds || []).length);
    }, 0);
    var comentarios = dados.treinos.reduce(function (s, t) {
      return s + ((t.comentarios || []).length);
    }, 0);
    var cfg = dados.configRanking;
    var vencedorMunicipal = ranking(cfg.cidade, null)[0];
    var vencedorGlobal = ranking(null, null)[0];

    $("aba-resumo").innerHTML =
      "<h2>📊 Totais</h2>" +
      '<div class="grade-totais">' +
      cartaoTotal("👥", dados.usuarios.length, "usuários") +
      cartaoTotal("🏃", dados.treinos.length, "treinos") +
      cartaoTotal("📏", km(total), "km no total") +
      cartaoTotal("📅", dados.treinos.filter(function (t) { return t.criadoEm >= semana; }).length, "treinos na semana") +
      cartaoTotal("❤️", curtidas, "curtidas") +
      cartaoTotal("💬", comentarios, "comentários") +
      cartaoTotal("🚩", dados.denuncias.filter(function (d) { return d.status === "ABERTA"; }).length, "denúncias abertas") +
      cartaoTotal("⚠️", dados.treinos.filter(function (t) { return t.sinalizadoTrapaca; }).length, "treinos sinalizados") +
      cartaoTotal("👥", dados.grupos.length, "grupos") +
      cartaoTotal("⚔️", dados.desafios.length, "desafios") +
      cartaoTotal("✉️", dados.mensagens.length, "mensagens") +
      cartaoTotal("🚫", dados.usuarios.filter(function (u) { return u.banido; }).length, "usuários banidos") +
      "</div>" +
      "<h3>🏆 Vencedores da semana</h3>" +
      '<div class="card">' +
      "<p><strong>Municipal (" + esc(cfg.cidade) + "):</strong> " +
      (vencedorMunicipal
        ? esc(vencedorMunicipal.usuario.nome) + " (@" + esc(vencedorMunicipal.usuario.usuario) + ") • " + km(vencedorMunicipal.km)
        : "ninguém pontuou ainda") + "</p>" +
      "<p><strong>Global (Brasil):</strong> " +
      (vencedorGlobal
        ? esc(vencedorGlobal.usuario.nome) + " (@" + esc(vencedorGlobal.usuario.usuario) + ") • " + km(vencedorGlobal.km)
        : "ninguém pontuou ainda") + "</p>" +
      '<p class="suave">Incentivo: ' + esc(cfg.premio) + " (" +
      esc(String(cfg.tipoIncentivo || "DINHEIRO").toLowerCase()) +
      ") • Patrocínio: " + esc(cfg.patrocinador) + "</p></div>" +
      "<h3>🆕 Últimos treinos</h3>" +
      dados.treinos.slice()
        .sort(function (a, b) { return b.criadoEm - a.criadoEm; })
        .slice(0, 8)
        .map(function (t) {
          return '<p class="suave">• ' + esc(t.titulo) + " — " +
            esc(nomeUsuario(t.donoId)) + " • " + km(t.distanciaKm) +
            " • " + dataHora(t.criadoEm) + "</p>";
        }).join("");
  }

  function renderUsuarios(busca) {
    busca = (busca || "").toLowerCase();
    var lista = dados.usuarios.filter(function (u) {
      return !busca ||
        String(u.nome).toLowerCase().indexOf(busca) >= 0 ||
        String(u.usuario).toLowerCase().indexOf(busca.replace("@", "")) >= 0 ||
        String(u.cidade || "").toLowerCase().indexOf(busca) >= 0;
    });
    var linhas = lista.map(function (u) {
      var seguidores = dados.usuarios.filter(function (x) {
        return (x.seguindoIds || []).indexOf(u.id) >= 0;
      }).length;
      var treinos = dados.treinos.filter(function (t) { return t.donoId === u.id; }).length;
      return '<tr class="' + (u.banido ? "banido" : "") + '">' +
        "<td><strong>" + esc(u.nome) + "</strong>" + (u.isAdmin ? ' <span class="verde">admin 👑</span>' : "") +
        (u.banido ? ' <span class="laranja"><strong>banido</strong></span>' : "") +
        '<br><span class="suave">@' + esc(u.usuario) + " • " + esc(u.cidade || "") + "</span></td>" +
        "<td>" + esc(u.telefone || "—") + '<br><span class="suave">' + esc(u.email || "") + "</span></td>" +
        "<td>" + esc(u.dataNascimento || "—") + "</td>" +
        "<td>" + km(totalKm(u.id)) + '<br><span class="suave">' + treinos + " treino(s)</span></td>" +
        "<td>" + seguidores + " / " + ((u.seguindoIds || []).length) + "</td>" +
        "<td>" + dataHora(u.criadoEm) + "</td>" +
        '<td><div class="acoes">' +
        '<button class="btn btn-pequeno ' + (u.banido ? "btn-verde" : "btn-laranja") +
        '" data-acao="banir" data-id="' + esc(u.id) + '">' +
        (u.banido ? "Desbanir" : "Banir") + "</button>" +
        '<button class="btn btn-pequeno btn-claro" data-acao="admin" data-id="' + esc(u.id) + '">' +
        (u.isAdmin ? "Tirar admin" : "Tornar admin") + "</button>" +
        "</div></td></tr>";
    }).join("");

    $("aba-usuarios").innerHTML =
      "<h2>👥 Usuários (" + dados.usuarios.length + ")</h2>" +
      '<input class="busca" id="busca-usuario" type="search" ' +
      'placeholder="Buscar por nome, @ ou cidade" value="' + esc(busca) + '">' +
      "<table><thead><tr><th>Pessoa</th><th>Contato</th><th>Nascimento</th>" +
      "<th>Km / treinos</th><th>Seguidores / seguindo</th><th>Cadastro</th><th>Ações</th>" +
      "</tr></thead><tbody>" +
      (linhas || '<tr><td colspan="7" class="suave">Nenhum usuário encontrado.</td></tr>') +
      "</tbody></table>";

    $("busca-usuario").addEventListener("input", function (e) {
      var valor = e.target.value;
      renderUsuarios(valor);
      var campo = $("busca-usuario");
      campo.focus();
      campo.setSelectionRange(valor.length, valor.length);
    });
  }

  function linhaTreino(t) {
    var denuncias = dados.denuncias.filter(function (d) {
      return d.treinoId === t.id && d.status === "ABERTA";
    }).length;
    return '<tr class="' + (t.sinalizadoTrapaca ? "alerta" : "") + '">' +
      "<td><strong>" + esc(t.titulo) + "</strong>" +
      (t.sinalizadoTrapaca ? '<br><span class="laranja">⚠️ ' + esc(t.motivoSinalizacao || "Sinalizado como trapaça") + "</span>" : "") +
      (t.removidoPeloAdmin ? '<br><span class="laranja">Removido pelo administrador</span>' : "") +
      "</td>" +
      "<td>" + esc(nomeUsuario(t.donoId)) + "</td>" +
      "<td>" + esc(t.modalidade) + "<br>" + km(t.distanciaKm) + " • " + duracao(t.duracaoSegundos) + "</td>" +
      "<td>" + esc(t.cidade || "") + "<br>" + dataHora(t.criadoEm) + "</td>" +
      "<td>❤️ " + ((t.curtidasIds || []).length) + "<br>💬 " + ((t.comentarios || []).length) +
      (denuncias ? "<br>🚩 " + denuncias : "") + "</td>" +
      '<td><div class="acoes">' +
      (t.removidoPeloAdmin
        ? '<button class="btn btn-pequeno btn-verde" data-acao="restaurar-treino" data-id="' + esc(t.id) + '">Restaurar</button>'
        : '<button class="btn btn-pequeno btn-laranja" data-acao="remover-treino" data-id="' + esc(t.id) + '">Remover</button>') +
      (t.sinalizadoTrapaca
        ? '<button class="btn btn-pequeno btn-verde" data-acao="liberar-treino" data-id="' + esc(t.id) + '">Não é trapaça</button>'
        : "") +
      "</div></td></tr>";
  }

  function tabelaTreinos(lista) {
    return "<table><thead><tr><th>Treino</th><th>Dono</th><th>Modalidade</th>" +
      "<th>Cidade / data</th><th>Interação</th><th>Ações</th></tr></thead><tbody>" +
      (lista.map(linhaTreino).join("") ||
        '<tr><td colspan="6" class="suave">Nenhum treino aqui.</td></tr>') +
      "</tbody></table>";
  }

  function renderTreinos() {
    var lista = dados.treinos.slice()
      .sort(function (a, b) { return b.criadoEm - a.criadoEm; });
    $("aba-treinos").innerHTML =
      "<h2>🏃 Todos os treinos (" + lista.length + ")</h2>" + tabelaTreinos(lista);
  }

  function renderTrapacas() {
    var lista = dados.treinos
      .filter(function (t) { return t.sinalizadoTrapaca; })
      .sort(function (a, b) { return b.criadoEm - a.criadoEm; });
    $("aba-trapacas").innerHTML =
      "<h2>⚠️ Treinos sinalizados (" + lista.length + ")</h2>" +
      '<p class="suave">Velocidade impossível para a modalidade. Já estão fora do ' +
      "ranking. Confere e decide: remover de vez ou liberar.</p>" +
      (lista.length ? tabelaTreinos(lista)
        : '<p class="verde"><strong>Nenhuma trapaça sinalizada. Tudo limpo! ✅</strong></p>');
  }

  function renderDenuncias() {
    var lista = dados.denuncias.slice()
      .sort(function (a, b) { return b.criadoEm - a.criadoEm; });
    var linhas = lista.map(function (d) {
      var treino = dados.treinos.find(function (t) { return t.id === d.treinoId; });
      return '<tr class="' + (d.status === "ABERTA" ? "alerta" : "") + '">' +
        "<td><strong>" + esc(d.motivo) + "</strong><br>" +
        '<span class="suave">' + dataHora(d.criadoEm) + "</span></td>" +
        "<td>" + (treino ? esc(treino.titulo) : "(treino apagado)") +
        '<br><span class="suave">' +
        (treino ? esc(nomeUsuario(treino.donoId)) : "") + "</span></td>" +
        "<td>" + esc(nomeUsuario(d.denuncianteId)) + "</td>" +
        "<td>" + esc(d.status) + "</td>" +
        '<td><div class="acoes">' +
        (d.status === "ABERTA"
          ? '<button class="btn btn-pequeno btn-verde" data-acao="resolver-denuncia" data-id="' + esc(d.id) + '">Resolver</button>' +
            (treino && !treino.removidoPeloAdmin
              ? '<button class="btn btn-pequeno btn-laranja" data-acao="remover-denunciado" data-id="' + esc(d.id) + '">Remover treino</button>'
              : "") +
            '<button class="btn btn-pequeno btn-claro" data-acao="descartar-denuncia" data-id="' + esc(d.id) + '">Descartar</button>'
          : "") +
        "</div></td></tr>";
    }).join("");

    $("aba-denuncias").innerHTML =
      "<h2>🚩 Denúncias (" + lista.length + ")</h2>" +
      (lista.length
        ? "<table><thead><tr><th>Motivo</th><th>Treino</th><th>Denunciou</th>" +
          "<th>Status</th><th>Ações</th></tr></thead><tbody>" + linhas + "</tbody></table>"
        : '<p class="verde"><strong>Nenhuma denúncia. A turma tá comportada ✅</strong></p>');
  }

  function renderIncentivo() {
    var c = dados.configRanking;
    $("aba-incentivo").innerHTML =
      "<h2>🏆 Incentivo do ranking</h2>" +
      '<p class="suave">Tu cadastra e edita quando quiser: pode ser dinheiro, ' +
      "produto ou patrocínio de loja. Aparece no topo do ranking com banner.</p>" +
      '<div class="banner-incentivo">' +
      (c.bannerImagemUri ? '<img src="' + esc(c.bannerImagemUri) + '" alt="Banner do incentivo">' : "") +
      '<div class="suave"><strong>' + esc(c.bannerTexto || "") + "</strong></div>" +
      '<div class="suave">Incentivo (' + esc(String(c.tipoIncentivo || "DINHEIRO").toLowerCase()) + ")</div>" +
      '<div class="premio">' + esc(c.premio) + "</div>" +
      "<div><strong>Patrocínio: " + esc(c.patrocinador) + "</strong></div>" +
      '<p class="suave">' + esc(c.descricao) + "</p></div>" +
      '<form id="form-incentivo" class="form-grade">' +
      '<label>Tipo de incentivo<select id="inc-tipo">' +
      ["DINHEIRO", "PRODUTO", "PATROCINIO"].map(function (tipo) {
        var rotulo = { DINHEIRO: "Dinheiro", PRODUTO: "Produto", PATROCINIO: "Patrocínio" }[tipo];
        return '<option value="' + tipo + '"' +
          (c.tipoIncentivo === tipo ? " selected" : "") + ">" + rotulo + "</option>";
      }).join("") + "</select></label>" +
      '<label>Valor / produto / patrocínio<input id="inc-premio" value="' + esc(c.premio) + '" required></label>' +
      '<label>Patrocinador / loja<input id="inc-patrocinador" value="' + esc(c.patrocinador) + '"></label>' +
      '<label>Texto do banner<input id="inc-banner" value="' + esc(c.bannerTexto || "") + '"></label>' +
      '<label>Imagem do banner (link, opcional)<input id="inc-imagem" value="' + esc(c.bannerImagemUri || "") + '"></label>' +
      '<label>Cidade do ranking municipal<input id="inc-cidade" value="' + esc(c.cidade) + '"></label>' +
      '<label>Descrição / regras<textarea id="inc-descricao" rows="2">' + esc(c.descricao) + "</textarea></label>" +
      '<label><input type="checkbox" id="inc-ativo"' + (c.ativo ? " checked" : "") +
      "> Incentivo ativo no ranking</label>" +
      '<div><button class="btn btn-verde btn-grande" type="submit">Salvar incentivo</button></div>' +
      "</form>";

    $("form-incentivo").addEventListener("submit", function (e) {
      e.preventDefault();
      dados.configRanking = {
        cidade: $("inc-cidade").value.trim() || c.cidade,
        tipoIncentivo: $("inc-tipo").value,
        premio: $("inc-premio").value.trim(),
        patrocinador: $("inc-patrocinador").value.trim(),
        descricao: $("inc-descricao").value.trim(),
        bannerTexto: $("inc-banner").value.trim(),
        bannerImagemUri: $("inc-imagem").value.trim() || null,
        ativo: $("inc-ativo").checked
      };
      salvarDoc("configRanking", "principal", dados.configRanking)
        .then(function () {
          aviso("Incentivo salvo ✓ Já aparece no ranking.");
          renderTudo();
        })
        .catch(erroSalvar);
    });
  }

  function renderAnuncios() {
    var linhas = dados.anuncios.map(function (a) {
      return "<tr><td><strong>" + esc(a.loja) + "</strong>" +
        (a.ativo ? ' <span class="verde">ATIVO</span>' : ' <span class="suave">pausado</span>') +
        '<br><span class="suave">' + esc(a.texto) + "</span></td>" +
        "<td>" + esc(a.cidade || "") + "</td>" +
        "<td>" + (a.link ? '<a class="verde" href="' + esc(a.link) + '" target="_blank" rel="noopener">abrir link</a>' : "—") + "</td>" +
        '<td><div class="acoes">' +
        '<button class="btn btn-pequeno btn-claro" data-acao="pausar-anuncio" data-id="' + esc(a.id) + '">' +
        (a.ativo ? "Pausar" : "Ativar") + "</button>" +
        '<button class="btn btn-pequeno btn-laranja" data-acao="excluir-anuncio" data-id="' + esc(a.id) + '">Excluir</button>' +
        "</div></td></tr>";
    }).join("");

    $("aba-anuncios").innerHTML =
      "<h2>📣 Anúncios no feed</h2>" +
      '<p class="suave">Card pequeno e discreto no meio dos treinos, de vez em ' +
      "quando. Nada de tela cheia travando o povo.</p>" +
      '<form id="form-anuncio" class="form-grade">' +
      '<label>Nome da loja<input id="anu-loja" required></label>' +
      '<label>Texto do anúncio<input id="anu-texto" required></label>' +
      '<label>Cidade<input id="anu-cidade" value="Portel/PA"></label>' +
      '<label>Imagem (link, opcional)<input id="anu-imagem"></label>' +
      '<label>Link ao tocar (opcional)<input id="anu-link" placeholder="https://wa.me/..."></label>' +
      '<label><input type="checkbox" id="anu-ativo" checked> Anúncio ativo</label>' +
      '<div><button class="btn btn-verde btn-grande" type="submit">Cadastrar anúncio</button></div>' +
      "</form>" +
      "<h3>Anúncios cadastrados (" + dados.anuncios.length + ")</h3>" +
      (dados.anuncios.length
        ? "<table><thead><tr><th>Anúncio</th><th>Cidade</th><th>Link</th><th>Ações</th></tr></thead><tbody>" +
          linhas + "</tbody></table>"
        : '<p class="suave">Nenhum anúncio cadastrado.</p>');

    $("form-anuncio").addEventListener("submit", function (e) {
      e.preventDefault();
      var anuncio = {
        id: "anu_" + Date.now(),
        loja: $("anu-loja").value.trim(),
        texto: $("anu-texto").value.trim(),
        cidade: $("anu-cidade").value.trim() || "Portel/PA",
        imagemUri: $("anu-imagem").value.trim() || null,
        link: $("anu-link").value.trim(),
        ativo: $("anu-ativo").checked,
        criadoEm: Date.now()
      };
      dados.anuncios.unshift(anuncio);
      var copia = Object.assign({}, anuncio);
      delete copia.id;
      salvarDoc("anuncios", anuncio.id, copia)
        .then(function () { aviso("Anúncio cadastrado ✓"); renderTudo(); })
        .catch(erroSalvar);
    });
  }

  function listaRankingHtml(titulo, lista) {
    var medalhas = ["🥇", "🥈", "🥉"];
    return "<h3>" + esc(titulo) + "</h3>" +
      (lista.length
        ? lista.map(function (item, i) {
            return '<div class="ranking-linha' + (i === 0 ? " primeiro" : "") + '">' +
              '<div class="posicao">' + (medalhas[i] || (i + 1) + "º") + "</div>" +
              '<div class="quem"><strong>' + esc(item.usuario.nome) +
              (i === 0 ? ' <span class="verde">• VENCEDOR</span>' : "") +
              '</strong><br><span class="suave">@' + esc(item.usuario.usuario) +
              " • " + esc(item.usuario.cidade || "") + "</span></div>" +
              '<div class="km">' + km(item.km) + "</div></div>";
          }).join("")
        : '<p class="suave">Ninguém pontuou ainda nesta semana.</p>');
  }

  function renderRankings() {
    var html = "<h2>🏆 Rankings da semana</h2>" +
      listaRankingHtml(
        "Municipal • " + dados.configRanking.cidade,
        ranking(dados.configRanking.cidade, null)
      ) +
      listaRankingHtml("Global • Brasil", ranking(null, null));
    dados.grupos.forEach(function (grupo) {
      html += listaRankingHtml("Grupo: " + grupo.nome, ranking(null, grupo.id));
    });
    $("aba-rankings").innerHTML = html;
  }

  function renderConfiguracoes() {
    var c = dados.configuracoes;
    $("aba-configuracoes").innerHTML =
      "<h2>⚙️ Configurações do aplicativo</h2>" +
      '<form id="form-config" class="form-grade">' +
      '<label>Anúncio a cada quantos treinos no feed? (0 = sem anúncio)' +
      '<input id="cfg-a-cada" type="number" min="0" max="20" value="' +
      esc(c.anuncioACadaTreinos) + '"></label>' +
      '<label>Mensagem da tela de entrada<textarea id="cfg-boas-vindas" rows="2">' +
      esc(c.mensagemBoasVindas) + "</textarea></label>" +
      '<label><input type="checkbox" id="cfg-ranking"' +
      (c.rankingAtivo ? " checked" : "") + "> Ranking ativo (mostra o incentivo)</label>" +
      '<label><input type="checkbox" id="cfg-cadastro"' +
      (c.cadastroAberto ? " checked" : "") + "> Cadastro aberto (contas novas)</label>" +
      '<div><button class="btn btn-verde btn-grande" type="submit">Salvar configurações</button></div>' +
      "</form>" +
      "<h3>ℹ️ Sobre</h3>" +
      '<div class="card"><p><strong>NANO FITNESS • versão 1.0</strong></p>' +
      '<p class="suave">Corrida, caminhada e bike com feed, ranking municipal e ' +
      "global, grupos, desafios, mensagens e incentivo patrocinado.</p>" +
      '<p class="suave">' + dados.usuarios.length + " usuários • " +
      dados.treinos.length + " treinos • " + dados.grupos.length + " grupos • " +
      dados.desafios.length + " desafios</p></div>";

    $("form-config").addEventListener("submit", function (e) {
      e.preventDefault();
      dados.configuracoes = {
        anuncioACadaTreinos: Math.max(0, Math.min(20,
          parseInt($("cfg-a-cada").value, 10) || 0)),
        rankingAtivo: $("cfg-ranking").checked,
        cadastroAberto: $("cfg-cadastro").checked,
        mensagemBoasVindas: $("cfg-boas-vindas").value.trim()
      };
      salvarDoc("configuracoes", "principal", dados.configuracoes)
        .then(function () { aviso("Configurações salvas ✓"); renderTudo(); })
        .catch(erroSalvar);
    });
  }

  function renderTudo() {
    var abertas = dados.denuncias.filter(function (d) { return d.status === "ABERTA"; }).length;
    var trapacas = dados.treinos.filter(function (t) {
      return t.sinalizadoTrapaca && !t.removidoPeloAdmin;
    }).length;
    var seloD = $("selo-denuncias");
    seloD.textContent = abertas;
    seloD.classList.toggle("escondido", abertas === 0);
    var seloT = $("selo-trapacas");
    seloT.textContent = trapacas;
    seloT.classList.toggle("escondido", trapacas === 0);

    renderResumo();
    renderUsuarios("");
    renderTreinos();
    renderDenuncias();
    renderTrapacas();
    renderIncentivo();
    renderAnuncios();
    renderRankings();
    renderConfiguracoes();
  }

  function erroSalvar(e) {
    aviso("Não foi possível salvar: " + (e && e.message ? e.message : e));
  }

  // ---------------- ações (botões das tabelas) ----------------
  document.addEventListener("click", function (e) {
    var botao = e.target.closest("[data-acao]");
    if (!botao || !dados) return;
    var acao = botao.getAttribute("data-acao");
    var id = botao.getAttribute("data-id");

    function atualizarUsuario(campos) {
      var u = usuarioPorId(id);
      if (!u) return;
      Object.assign(u, campos);
      salvarDoc("usuarios", id, campos)
        .then(function () { aviso("Usuário atualizado ✓"); renderTudo(); })
        .catch(erroSalvar);
    }
    function atualizarTreino(campos, mensagem) {
      var t = dados.treinos.find(function (x) { return x.id === id; });
      if (!t) return;
      Object.assign(t, campos);
      salvarDoc("treinos", id, campos)
        .then(function () { aviso(mensagem); renderTudo(); })
        .catch(erroSalvar);
    }
    function atualizarDenuncia(campos, mensagem) {
      var d = dados.denuncias.find(function (x) { return x.id === id; });
      if (!d) return;
      Object.assign(d, campos);
      salvarDoc("denuncias", id, campos)
        .then(function () { aviso(mensagem); renderTudo(); })
        .catch(erroSalvar);
    }

    if (acao === "banir") {
      var u1 = usuarioPorId(id);
      atualizarUsuario({ banido: !(u1 && u1.banido) });
    } else if (acao === "admin") {
      var u2 = usuarioPorId(id);
      atualizarUsuario({ isAdmin: !(u2 && u2.isAdmin) });
    } else if (acao === "remover-treino") {
      atualizarTreino({ removidoPeloAdmin: true }, "Treino removido ✓");
    } else if (acao === "restaurar-treino") {
      atualizarTreino({ removidoPeloAdmin: false }, "Treino restaurado ✓");
    } else if (acao === "liberar-treino") {
      atualizarTreino(
        { sinalizadoTrapaca: false, motivoSinalizacao: null },
        "Treino liberado, voltou pro ranking ✓"
      );
    } else if (acao === "resolver-denuncia") {
      atualizarDenuncia({ status: "RESOLVIDA" }, "Denúncia resolvida ✓");
    } else if (acao === "descartar-denuncia") {
      atualizarDenuncia({ status: "DESCARTADA" }, "Denúncia descartada ✓");
    } else if (acao === "remover-denunciado") {
      var denuncia = dados.denuncias.find(function (x) { return x.id === id; });
      if (denuncia) {
        var treino = dados.treinos.find(function (x) { return x.id === denuncia.treinoId; });
        if (treino) {
          treino.removidoPeloAdmin = true;
          salvarDoc("treinos", treino.id, { removidoPeloAdmin: true }).catch(erroSalvar);
        }
        atualizarDenuncia({ status: "RESOLVIDA" }, "Treino removido e denúncia resolvida ✓");
      }
    } else if (acao === "pausar-anuncio") {
      var anuncio = dados.anuncios.find(function (x) { return x.id === id; });
      if (anuncio) {
        anuncio.ativo = !anuncio.ativo;
        salvarDoc("anuncios", id, { ativo: anuncio.ativo })
          .then(function () { aviso("Anúncio atualizado ✓"); renderTudo(); })
          .catch(erroSalvar);
      }
    } else if (acao === "excluir-anuncio") {
      dados.anuncios = dados.anuncios.filter(function (x) { return x.id !== id; });
      apagarDoc("anuncios", id)
        .then(function () { aviso("Anúncio excluído ✓"); renderTudo(); })
        .catch(erroSalvar);
    }
  });

  // ---------------- abas ----------------
  $("abas").addEventListener("click", function (e) {
    var botao = e.target.closest("[data-aba]");
    if (!botao) return;
    var aba = botao.getAttribute("data-aba");
    document.querySelectorAll(".aba").forEach(function (b) {
      b.classList.toggle("ativa", b === botao);
    });
    document.querySelectorAll(".secao").forEach(function (secao) {
      secao.classList.toggle("escondido", secao.id !== "aba-" + aba);
    });
  });

  // ---------------- login ----------------
  function abrirPainel() {
    $("tela-login").classList.add("escondido");
    $("tela-painel").classList.remove("escondido");
    $("btn-sair").classList.remove("escondido");
    renderTudo();
  }

  $("btn-sair").addEventListener("click", function () {
    function voltar() {
      dados = null;
      $("tela-painel").classList.add("escondido");
      $("tela-login").classList.remove("escondido");
      $("btn-sair").classList.add("escondido");
    }
    if (firebaseLigado && auth) {
      authMod.signOut(auth).then(voltar).catch(voltar);
    } else {
      voltar();
    }
  });

  $("form-login").addEventListener("submit", function (e) {
    e.preventDefault();
    var email = $("login-email").value.trim();
    var senha = $("login-senha").value;
    var erro = $("login-erro");
    erro.classList.add("escondido");

    if (!firebaseLigado) {
      dados = dadosDemo();
      abrirPainel();
      aviso("Modo demonstração: dados de exemplo, nada é salvo de verdade.");
      return;
    }

    carregarFirebase()
      .then(function () {
        return authMod.signInWithEmailAndPassword(auth, email, senha);
      })
      .then(function (credencial) {
        var uid = credencial.user.uid;
        return Promise.all([
          firestore.getDoc(firestore.doc(db, "administradores", uid)),
          firestore.getDoc(firestore.doc(db, "usuarios", uid))
        ]).then(function (docs) {
          var ehAdmin = docs[0].exists() ||
            (docs[1].exists() && docs[1].data().isAdmin === true);
          if (!ehAdmin) {
            throw new Error(
              "Essa conta não é de administrador. Cria o documento " +
              "administradores/" + uid + " no Firestore."
            );
          }
        });
      })
      .then(lerDadosFirebase)
      .then(abrirPainel)
      .catch(function (e2) {
        erro.textContent = "Não foi possível entrar: " +
          (e2 && e2.message ? e2.message : e2);
        erro.classList.remove("escondido");
      });
  });

  $("modo").textContent = firebaseLigado
    ? "Firebase ligado ☁️"
    : "Modo demonstração";
})();
