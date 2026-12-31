# Wilson Lanches (Android PDV Offline)

Aplicativo Android nativo (Kotlin + Jetpack Compose Material 3 + Room SQLite) **offline-first** para o caixa do **Wilson Lanches**, com operação local completa (sem fotos nos produtos — apenas número, nome, ingredientes e valor em `R$`) e **verificação/atualização direta dentro do aplicativo** quando houver internet.

## Download do APK (v1.2.0)

- **Download direto:** [CaixaLanchonete.apk](https://github.com/joaovictor0902/caixa-lanchonete/raw/main/releases/CaixaLanchonete.apk)
- **Página da Release:** [v1.2.0](https://github.com/joaovictor0902/caixa-lanchonete/releases/tag/v1.2.0)
- **Tamanho:** 1,5 MB (`1.549.218` bytes — otimizado com R8)
- **SHA-256:** `4791c8410b43273588b126c2d235e0beea26db936c4d871d30377ea8cf2c93d9`
- **Versão:** `1.2.0` (`versionCode = 3`) — mantém o mesmo certificado de assinatura das versões `1.0.0` e `1.1.0`, preservando todas as vendas e preços ao atualizar por cima.

### Como instalar / atualizar no celular Android (7.0+)
- **Quem já está na `v1.1.0`:** basta abrir o aplicativo com internet e confirmar **`Atualizar agora`** no aviso automático na tela inicial (ou tocar em **`v1.1.0 • Atualizar`** no topo do Caixa).
- **Instalação manual:** baixe o arquivo `CaixaLanchonete.apk` pelo link acima, abra no gerenciador de arquivos e permita a instalação desta fonte se o Android solicitar.

---

## Novidades da v1.2.0

- **Nome atualizado para `Wilson Lanches`** no ícone do celular, cabeçalho do caixa, diálogos e relatório compartilhável.
- **Todas as Bebidas e Sucos do cardápio** (40 itens):
  - **27 ativos:** refrigerantes/águas (`Coca 2L`, `1L`, `600ml`, `290ml`, `Lata`, `Guaraná Antarctica Lata`, `Garoto 2L`, `Tubaína 600ml`, `Água Mineral`, `Água c/ Gás`, `Fanta Lata`, `Sprite Lata`, `Schweppes Lata`) e 14 sucos 500ml com água (`R$ 10,00`) e com leite (`R$ 15,00`).
  - **13 inativos** (marcados com `—` na foto): `Pepsi Twist 2L`/`Lata`, `Guaraná Antarctica 2L`, `Soda Lata`, `Água Tônica Lata`, `Kuat Lata` e os 7 sucos com água `700ml`.
- **Lanches Doces (29 a 32)** cadastrados como inativos para ativar e precificar quando desejar (`Chocolate Preto`, `Chocolate Branco`, `Sensação`, `Prestígio`).
- **Botão explícito de `Inativar` / `Ativar` produtos** + barra de busca na aba **Cardápio** e filtro rápido **`Lanches | Bebidas | Todos`** no **Caixa**.
- **Contagem separada de Bebidas Vendidas** na aba **Vendas** e no resumo compartilhado (WhatsApp).

---

## Funcionalidades (3 abas)

### 1. Caixa
- Busca rápida por número (ex.: `15`), nome do lanche (ex.: `bacon`) ou bebida (ex.: `coca`, `suco`).
- Filtros rápidos **`Lanches`**, **`Bebidas`** e **`Todos`**.
- Controles **`- qty +`** direto no card (com seletor **"Remover qual ...?"** se houver variações com adicionais diferentes) e botão **`Remover`** na faixa rápida de adicionais.
- Adicionais rápidos (1 toque para o último lanche) ou botão **`+ Adicional`** em cada lanche da comanda (oculto automaticamente nas bebidas).
- Opção **`Marcar como Pago (Adiantado)`** com seleção rápida (`PIX`, `Dinheiro`, `Cartão`) e fechamento com situação (**`Pago agora`**, **`Pago adiantado`**, **`Pendente`**) e calculadora opcional de **troco**.
- Verificação automática e manual de atualizações no cabeçalho (**`v1.2.0 • Atualizar`**).

### 2. Vendas
- Filtro por período: **Hoje**, **Ontem** ou **Tudo**.
- Resumo compacto com **Faturamento**, **Pedidos**, **Lanches**, **Bebidas** e **Adicionais**, além da faixa **Recebido vs Pendente**.
- Contagem detalhada separada por **Lanche Vendido**, **Bebida Vendida** e **Adicional Vendido**.
- Histórico completo com badges **`PAGO`**, **`PAGO ADIANTADO`** e **`PENDENTE`**, botão **`Marcar como Pago`** nos pedidos pendentes, estorno/exclusão de pedido, compartilhamento do resumo (WhatsApp) e opção de zerar o período com confirmação dupla.

### 3. Cardápio
- Busca rápida em todos os produtos (ativos e inativos) e filtros **`Lanches`**, **`Bebidas`**, **`Adicionais`** e **`Inativos`**.
- **32 lanches** (`01`–`17` e `26`–`28` ativos; `18`–`25` e `29`–`32` inativos).
- **40 bebidas e sucos** (27 ativos + 13 inativos).
- **11 adicionais** (`R$ 5,00` cada, todos editáveis).
- Botão visível **`Inativar`** / **`Ativar`** (além da chave Switch), edição de preço/dados, criação de novos itens e restauração do cardápio padrão com confirmação.

---

## Como compilar localmente

Requisitos: JDK 17+, Android SDK (`platforms/android-35` e `build-tools/35.0.0`) e Gradle 8.8+.

```bash
# Testes unitários
gradle testDebugUnitTest

# APK Release (usa debug keystore se keystore.properties não existir)
gradle assembleRelease
```

Para assinar com seu próprio keystore release, crie um arquivo `keystore.properties` na raiz (ignorado pelo Git):

```properties
storeFile=keystore/release.jks
storePassword=SUA_SENHA
keyAlias=SEU_ALIAS
keyPassword=SUA_SENHA_DA_CHAVE
```
