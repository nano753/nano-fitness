// Configuração do Firebase do NANO FITNESS (projeto NOVO, separado da LEZON).
//
// Como ligar:
// 1. Firebase Console > Configurações do projeto > Seus apps > Adicionar app Web.
// 2. Copie o objeto firebaseConfig que o console mostra e cole aqui embaixo,
//    trocando os valores "COLE_AQUI".
// 3. Ative Authentication (E-mail/senha) e crie tua conta de administrador.
// 4. No Firestore, crie o documento administradores/{teu-uid} (vazio mesmo)
//    para o painel reconhecer que tu é o dono.
// 5. Publique as regras de ../firebase/firestore.rules.
//
// Enquanto estiver "COLE_AQUI", o painel abre em modo demonstração,
// com dados de exemplo, para tu ver como ele fica. Nenhuma chave secreta
// de servidor vai aqui: essa configuração web é pública por natureza,
// quem protege os dados são as regras do Firestore.
window.NANO_FITNESS_FIREBASE_CONFIG = {
  apiKey: "COLE_AQUI",
  authDomain: "COLE_AQUI",
  projectId: "COLE_AQUI",
  storageBucket: "COLE_AQUI",
  messagingSenderId: "COLE_AQUI",
  appId: "COLE_AQUI"
};
