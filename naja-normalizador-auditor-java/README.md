# NAJA — Normalizador e auditor Java 2.0.0

Aplicação desktop para normalizar textos selecionados em fontes Java e auditar código-fonte. A interface usa JavaFX e Spring Boot; o histórico fica em H2 no perfil do usuário. A versão 2.0 também traz scripts para gerar instaladores nativos em Windows, Linux e macOS.

## O que mudou na versão 2.0

- Versão Maven atualizada para **2.0.0**.
- JAR simples separado do JAR executável Spring Boot (`-exec.jar`), para que o `jpackage` receba a aplicação e as dependências sem depender do carregador de JAR aninhado do Spring Boot.
- Scripts automatizados de empacotamento para os três sistemas operacionais.
- Persistência H2 movida para a pasta de dados do usuário, evitando tentar gravar dentro da pasta de instalação, que pode ser somente leitura.
- Ícones nativos: `.ico` para Windows, PNG para Linux e conversão PNG → `.icns` no macOS.

## Requisitos para desenvolver e executar a partir do código

- **JDK 25** (JDK completo; não apenas JRE).
- **Maven 3.9 ou posterior** no `PATH`.
- Conexão com a internet na primeira compilação para baixar as dependências Maven.
- Para executar uma compilação local, não é necessário instalar JavaFX separadamente: o Maven resolve as dependências declaradas no `pom.xml`.

Confira as versões antes de começar:

```text
java -version
javac -version
mvn -version
```

Todos devem apontar para Java 25. Se houver várias instalações Java, configure `JAVA_HOME` para o JDK 25 e coloque `$JAVA_HOME/bin` (macOS/Linux) ou `%JAVA_HOME%\bin` (Windows) no início do `PATH`.

## Obter o projeto e importar no Eclipse

1. Extraia o ZIP para uma pasta local que não seja sincronizada durante a compilação, se possível.
2. No Eclipse IDE 2026-09, use **File → Import… → Maven → Existing Maven Projects** e selecione a pasta extraída.
3. Confirme o JDK em **Window → Preferences → Java → Installed JREs** e selecione o JDK 25.
4. No projeto, confirme **Properties → Java Build Path → Libraries** e **Properties → Java Compiler** com nível 25.
5. Clique com o botão direito no projeto e escolha **Maven → Update Project…**.

Para iniciar pelo Eclipse, use a configuração Maven com o goal `clean javafx:run`. Evite executar a classe `NormalizadorApplication` diretamente por **Run As → Java Application**, pois esse caminho pode deixar de configurar o runtime JavaFX.

## Compilar, testar e executar

Na pasta raiz, rode os comandos abaixo.

### Compilar e executar os testes

```bash
mvn clean test
```

### Criar os JARs

```bash
mvn clean package
```

O build produz um JAR simples em `target/naja-normalizador-auditor-java-2.0.0.jar`, usado pelos scripts nativos, e um JAR executável Spring Boot com sufixo `-exec.jar` para execução de linha de comando quando suportada pelo ambiente.

### Abrir a aplicação JavaFX via Maven

```bash
mvn javafx:run
```

A tela de abertura aparece enquanto o contexto Spring e a interface são inicializados. Ao fechar a janela, o contexto Spring é encerrado.

## Funções

### Normalizar projeto

Selecione a pasta raiz do projeto. A aplicação percorre os arquivos `.java`, ignorando `.git`, `target`, `.settings`, `.idea` e `.mvn`. Ela remove marcas diacríticas apenas nos textos das chamadas configuradas de console, construtores de exceção, `@DisplayName` e logger; comentários e Javadocs permanecem intactos. A gravação altera os fontes selecionados: faça backup ou use controle de versão e leia a prévia/confirmação antes de prosseguir.

### Auditar projeto

A auditoria é somente leitura. Usa a AST do compilador Java para reportar métodos com complexidade cognitiva elevada, literais `String` repetidos e imports explícitos possivelmente não utilizados. A verificação de imports é heurística: não faz resolução semântica completa e não avalia imports curinga. O relatório inclui um prompt sugerido para uma revisão assistida; a aplicação não envia fontes para serviços externos de IA.

### Histórico e pasta de dados

O histórico de normalização é mantido no H2 em modo arquivo. A base fica em:

- Windows: `%USERPROFILE%\.naja\data\normalizer-db.mv.db`
- Linux/macOS: `~/.naja/data/normalizer-db.mv.db`

A pasta é criada automaticamente na primeira inicialização. Para fazer backup, feche a aplicação e copie a pasta `.naja` do seu perfil de usuário. Não coloque dados da base dentro da pasta de instalação.

### Sobre

A tela Sobre identifica William Lima (`wwlima@gmail.com`) como desenvolvedor responsável e informa que o Mago, assistente de IA da Inner AI, apoiou o desenvolvimento. O modelo usado pode variar por sessão; o programa não contém integração de IA e não transmite o código analisado a um serviço externo.

## Gerar instaladores nativos

Os scripts estão em `scripts/`. Eles constroem a aplicação, copiam as dependências Maven de runtime para o pacote, incluem JavaFX no runtime gerado e chamam o `jpackage` do JDK 25. O instalador resultante inclui um runtime Java e, em geral, **não exige que o usuário final instale Java**.

**Cada pacote precisa ser construído no sistema operacional e arquitetura que ele atenderá.** `jpackage` não produz instaladores Windows, Linux e macOS a partir de uma única máquina. Execute o script correspondente em cada sistema; para Intel e ARM, construa na arquitetura de destino.

### Windows — instalador `.exe`

Requisitos no Windows:

- JDK 25 e Maven no `PATH`; `JAVA_HOME` deve apontar para o JDK.
- WiX Toolset disponível no `PATH`. Para compatibilidade com o JDK 25 e com o fluxo validado neste projeto, use WiX Toolset **3.14.1** (`candle.exe` e `light.exe`).
- Para conferir o ambiente, rode `where jpackage`, `where candle`, `where light` e `mvn -version`.

No **CMD**, entre na pasta extraída do projeto e rode o script:

```cmd
cd /d C:\caminho\para\naja-2.0.0
set "JAVA_HOME=C:\Java\jdk-25.0.2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
call scripts\package-windows.cmd
```

Troque o caminho de `JAVA_HOME` pelo local real do seu JDK. O script executa testes/empacotamento Maven e gera a saída em `target\dist\windows`. O instalador inclui ícone, atalho e grupo do Menu Iniciar `NAJA`, com instalação por usuário.

### Linux — pacote `.deb` ou `.rpm`

Requisitos:

- JDK 25, Maven e `JAVA_HOME` configurado.
- Debian/Ubuntu: `fakeroot` e `dpkg-deb` (em Ubuntu/Debian, normalmente `sudo apt install fakeroot dpkg-dev`).
- Fedora/RHEL e compatíveis: `rpmbuild` (normalmente fornecido pelo pacote `rpm-build`).

No terminal, na raiz do projeto:

```bash
export JAVA_HOME="/caminho/para/jdk-25"
export PATH="$JAVA_HOME/bin:$PATH"
bash scripts/package-linux.sh
```

O script escolhe `.deb` em Debian/Ubuntu e `.rpm` em sistemas com `rpmbuild`. Também é possível pedir o formato explicitamente:

```bash
bash scripts/package-linux.sh deb
bash scripts/package-linux.sh rpm
```

A saída fica em `target/dist/linux`. Instale o `.deb` com `sudo apt install ./target/dist/linux/*.deb` ou o `.rpm` com `sudo dnf install ./target/dist/linux/*.rpm` (ajuste para a distribuição utilizada).

### macOS — imagem `.dmg` ou pacote `.pkg`

Requisitos:

- macOS na arquitetura de destino, JDK 25 e Maven.
- `JAVA_HOME` configurado.
- `sips` e `iconutil`; para personalizar a imagem `.dmg`, instale também as Command Line Tools do Xcode (`xcode-select --install`).

No Terminal, na raiz do projeto:

```bash
export JAVA_HOME="/caminho/para/jdk-25"
export PATH="$JAVA_HOME/bin:$PATH"
bash scripts/package-macos.sh
```

Por padrão, cria `.dmg`; para gerar `.pkg`, passe `pkg`:

```bash
bash scripts/package-macos.sh pkg
```

A saída fica em `target/dist/macos`. A partir do ícone PNG incluso, o script gera o `.icns` temporário requerido pelo macOS. A versão gerada não é assinada nem notarizada: para distribuição pública fora do ambiente de desenvolvimento, configure assinatura Developer ID e notarização da Apple.

### Conferir a saída e solucionar problemas

- A saída dos instaladores fica em `target/dist/<windows|linux|macos>`; os arquivos intermediários ficam em `target/jpackage-input`.
- Na primeira execução, o Maven precisa de rede para baixar plugins e dependências. Depois, pode-se reconstruir com o cache local.
- Se o erro mencionar módulo `javafx.controls` ou runtime JavaFX ausente, confirme que o empacotamento está sendo executado no sistema/arquitetura alvo e que as dependências JavaFX foram copiadas para `target/jpackage-input/lib`.
- Se o erro mencionar `jdk.compiler`, verifique que está usando o JDK completo, não um JRE. A auditoria usa `com.sun.source.*` do módulo `jdk.compiler`.
- Se o script falhar ao criar instalador, confira as ferramentas nativas exigidas pelo seu sistema (WiX, fakeroot/dpkg-deb, rpmbuild ou ferramentas Xcode). A execução do `jpackage` e os diagnósticos do Maven são mostrados no terminal.
- A distribuição nativa empacota o runtime, mas os requisitos de sistema do JavaFX e da arquitetura continuam valendo para o computador de destino.

## Tecnologias e organização

- Java 25, Maven e Spring Boot 4.2.0.
- JavaFX 25, Lombok e H2.
- Pacotes `br.com.wwlima.naja`: `app`, `audit`, `domain`, `normalization`, `persistence`, `service` e `ui`.
- Strategy para regras de normalização; Repository para histórico; injeção de dependências Spring; responsabilidades separadas por camada conforme princípios SOLID.

## Referências oficiais de empacotamento

- [Oracle JDK 25 — visão geral do jpackage](https://docs.oracle.com/en/java/javase/25/jpackage/packaging-overview.html)
- [Oracle JDK 25 — empacotamento básico](https://docs.oracle.com/en/java/javase/25/jpackage/basic-packaging.html)
- [Oracle JDK 25 — imagens e runtimes](https://docs.oracle.com/en/java/javase/25/jpackage/image-and-runtime-modifications.html)
