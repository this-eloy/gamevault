# Gerenciador de Jogos

Aplicativo Android para gerenciar coleções de jogos, inspirado no [Backloggd](https://www.backloggd.com/).

---

## Sobre o projeto

O **Gerenciador de Jogos** permite que o usuário organize a própria biblioteca, catalogue jogos, avalie cada um deles e acompanhe tudo em um perfil personalizado.

O projeto foi desenvolvido em **Kotlin**, no **Android Studio**, para a disciplina de **Dispositivos Móveis 1**.

### Tecnologias utilizadas

- Kotlin
- Android Studio
- ViewBinding
- Room (banco de dados local)
- Steam API

---

## Equipe

| Integrante | Usuário no GitHub |
|---|---|
| Fábio | [tyt2222](https://github.com/tyt2222) |
| Leslie | [this-eloy](https://github.com/this-eloy) |

---

## Histórico de desenvolvimento

O projeto segue em desenvolvimento, e este histórico é atualizado conforme novas etapas são concluídas. Cada dia traz um resumo do que foi feito pela equipe e, logo abaixo, os commits correspondentes com o autor de cada um.

### 09/11/2026 — Início do projeto

Criação do repositório e da estrutura inicial do projeto Android em Kotlin, finalizando o dia com a primeira versão de protótipo do aplicativo.

- **Commit 1** (`1c87e50`) — Fábio (tyt2222): criação do repositório e da estrutura inicial do projeto.
- **Commit 2** (`7ed1253`) — Fábio (tyt2222): primeiro protótipo do app.

### 18/11/2026 — Identidade visual e navegação

Definição da paleta de cores do app, criação do menu de navegação e adição do layout da biblioteca. Ainda no mesmo dia, a paleta foi revista e substituída por uma nova.

- **Commit 3** (`cc3c652`) — Leslie (this-eloy): definição da paleta de cores, criação do menu lateral e adição do layout da biblioteca.
- **Commit 4** (`1e96f0b`) — Leslie (this-eloy): nova paleta de cores.

### 19/11/2026 — Ajustes de cores

Continuação do refinamento visual, com mudanças pontuais nas cores do aplicativo.

- **Commit 5** (`072b96b`) — Leslie (this-eloy): mudança nas cores.

### 22/11/2026 — Base técnica do app

Implementação do ViewBinding para acessar os elementos das telas, configuração do Room como banco de dados local para guardar os jogos e integração com a Steam API para buscar informações de jogos.

- **Commit 6** (`1ea2d2d`) — Fábio (tyt2222): implementação do ViewBinding, do Room e da Steam API.

### 23/11/2026 — Organização e biblioteca

Organização do versionamento do projeto, refinamento do layout da biblioteca, passagem dos textos para arquivos XML de tradução e ajustes no menu, que passou a ficar na parte inferior da tela principal.

- **Commit 7** (`e094872`) — Fábio (tyt2222): versionamento do projeto.
- **Commit 8** (`4f75905`) — Leslie (this-eloy): layout da biblioteca, traduções XML e menu.

### 26/11/2026 — Banco de dados, perfil e avaliação

Adição de novas funcionalidades ao app, atualização do banco de dados e da estrutura dos jogos e criação da tela de edição de perfil. A branch `projeto-viewbinding` foi integrada à principal por pull request. Também foi criada a tela de detalhes do jogo (`DetailActivity`), onde é possível avaliá-lo, e ajustada a configuração do `local.properties`.

- **Commit 9** (`4573d45`) — Fábio (tyt2222): novas funcionalidades.
- **Commit 10** (`135c4a6`) — Leslie (this-eloy): atualização do banco de dados e da estrutura de jogos e adição da edição de perfil.
- **Commit 11** (`bd20c35`) — Fábio (tyt2222): merge do pull request #1, vindo da branch `projeto-viewbinding` de this-eloy.
- **Commit 12** (`cb04cf6`) — Fábio (tyt2222): `DetailActivity` para avaliar os jogos e ajuste no `local.properties`.

### 28/11/2026 — Catálogo manual e perfil

Possibilidade de cadastrar um jogo manualmente, filtros na tela inicial e reformulação da exibição dos jogos. O perfil ganhou uma opção para ver todos os jogos de cada seção.

- **Commit 13** (`68db605`) — Leslie (this-eloy): catalogar jogo manualmente e filtros na home page.
- **Commit 14** (`c619822`) — Leslie (this-eloy): mudança na exibição dos jogos e opção de ver todos os jogos de cada seção do perfil.

---

## Como executar

### Passo a passo

1. Clone o repositório:
   ```bash
   git clone <url-do-repositorio>
   ```
2. Abra o projeto no Android Studio.
3. Configure a chave da Steam API no arquivo `local.properties`.
4. Aguarde a sincronização do Gradle.
5. Execute o app em um emulador ou em um dispositivo físico.

### Atenção ao executar na faculdade

A rede da faculdade possui um firewall que bloqueia o acesso à Steam. Por isso, ao rodar o app lá, os dados vindos da Steam API não serão carregados.

Para contornar o problema, é necessário **rotear a internet**, compartilhando a conexão de um celular (roteador/hotspot) e conectando o computador ou o emulador a essa rede.

---

## Disciplina

Dispositivos Móveis 1
