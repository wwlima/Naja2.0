package br.com.wwlima.naja.ui;

import java.io.File;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import br.com.wwlima.naja.domain.AuditProjectReport;
import br.com.wwlima.naja.domain.NormalizationReport;
import br.com.wwlima.naja.domain.RunSummary;
import br.com.wwlima.naja.persistence.NormalizationHistoryRepository;
import br.com.wwlima.naja.service.ProjectAuditService;
import br.com.wwlima.naja.service.ProjectNormalizationService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

/**
 * Constrói a interface desktop JavaFX do NAJA: menu, página inicial com
 * identidade visual, normalização confirmada, auditoria somente leitura,
 * histórico local e informações Sobre. Delega regras de negócio a serviços e
 * persistência ao repositório.
 */
public final class MainView {
	private final ProjectNormalizationService normalizationService;
	private final ProjectAuditService auditService;
	private final NormalizationHistoryRepository historyRepository;
	private final BorderPane root = new BorderPane();
	private final Label pageTitle = new Label("Bem-vindo");
	private final Label status = new Label("Escolha uma opção no menu para começar.");
	private final TextField directoryField = new TextField();
	private final TextField thresholdField = new TextField("15");
	private final TextArea results = new TextArea();
	private final VBox content = new VBox(16);
	private Path selectedDirectory;

	/**
	 * Constrói a instância e inicializa as dependências necessárias para a
	 * responsabilidade desta classe.
	 * 
	 * @param normalizationService valor utilizado pela operação conforme o papel
	 *                             indicado pelo parâmetro
	 * @param auditService         valor utilizado pela operação conforme o papel
	 *                             indicado pelo parâmetro
	 * @param historyRepository    valor utilizado pela operação conforme o papel
	 *                             indicado pelo parâmetro
	 * @return resultado produzido pela operação
	 */

	public MainView(ProjectNormalizationService normalizationService, ProjectAuditService auditService,
			NormalizationHistoryRepository historyRepository) {
		this.normalizationService = normalizationService;
		this.auditService = auditService;
		this.historyRepository = historyRepository;
		root.setLeft(buildMenu());
		root.setCenter(buildWorkspace());
		showHome();
	}

	/**
	 * Retorna a raiz visual que a aplicação hospeda na cena JavaFX.
	 * 
	 * @return resultado produzido pela operação
	 */

	public Parent getRoot() {
		return root;
	}

	/**
	 * Monta a barra lateral de navegação e associa cada opção de menu à respectiva
	 * tela.
	 * 
	 * @return resultado produzido pela operação
	 */

	private VBox buildMenu() {
		VBox menu = new VBox(12);
		menu.setPadding(new Insets(26, 18, 24, 18));
		menu.setPrefWidth(240);
		menu.setStyle("-fx-background-color: #132238;");
		ImageView brandLogo = new ImageView(
				new Image(MainView.class.getResource("/images/naja-logo.png").toExternalForm()));
		brandLogo.setFitWidth(194);
		brandLogo.setFitHeight(66);
		brandLogo.setPreserveRatio(true);
		brandLogo.setSmooth(true);
		brandLogo.setAccessibleText("NAJA — Normalizador e Auditor Java");
		StackPane brand = new StackPane(brandLogo);
		brand.setPadding(new Insets(7));
		brand.setStyle("-fx-background-color: white; -fx-background-radius: 8;");
		Button home = menuButton("Início");
		home.setOnAction(_ -> showHome());
		Button normalize = menuButton("Normalizar projeto");
		normalize.setOnAction(_ -> showNormalizer());
		Button audit = menuButton("Auditar projeto");
		audit.setOnAction(_ -> showAuditor());
		Button history = menuButton("Histórico");
		history.setOnAction(_ -> showHistory());
		Button about = menuButton("Sobre");
		about.setOnAction(_ -> showAbout());
		Region spacer = new Region();
		VBox.setVgrow(spacer, Priority.ALWAYS);
		Label version = new Label("Java 25 • H2 local");
		version.setStyle("-fx-text-fill: #a9b7c9;");
		menu.getChildren().addAll(brand, new Separator(), home, normalize, audit, history, about, spacer, version);
		return menu;
	}

	/**
	 * Cria um botão de navegação com largura integral, alinhamento à esquerda e
	 * estilo visual consistente com a barra lateral.
	 * 
	 * @param text valor utilizado pela operação conforme o papel indicado pelo
	 *             parâmetro
	 * @return resultado produzido pela operação
	 */

	private Button menuButton(String text) {
		Button button = new Button(text);
		button.setMaxWidth(Double.MAX_VALUE);
		button.setAlignment(Pos.CENTER_LEFT);
		button.setStyle(
				"-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 12 10;");
		return button;
	}

	/**
	 * Cria a área de trabalho da janela, posicionando título, mensagem de estado,
	 * separador e conteúdo variável das páginas.
	 * 
	 * @return resultado produzido pela operação
	 */

	private VBox buildWorkspace() {
		VBox workspace = new VBox(18);
		workspace.setPadding(new Insets(28, 34, 24, 34));
		workspace.setStyle("-fx-background-color: #f4f7fb;");
		pageTitle.setStyle("-fx-font-size: 25px; -fx-font-weight: bold; -fx-text-fill: #132238;");
		status.setStyle("-fx-text-fill: #536579; -fx-font-size: 13px;");
		content.setPadding(new Insets(8, 0, 0, 0));
		workspace.getChildren().addAll(pageTitle, status, new Separator(), content);
		VBox.setVgrow(content, Priority.ALWAYS);
		return workspace;
	}

	/**
	 * Apresenta a página inicial com a logo NAJA e cartões de acesso às funções de
	 * normalização e auditoria.
	 */

	private void showHome() {
		pageTitle.setText("Bem-vindo");
		status.setText("Normalize textos selecionados ou faça uma auditoria estática sem alterar os arquivos.");

		VBox normalizationCard = card("Normalizar projeto",
				"Remove acentos em mensagens de console, exceções, @DisplayName e logs. A gravação só acontece após confirmação.",
				"Normalizar projeto", this::showNormalizer);
		VBox auditCard = card("Auditar projeto",
				"Analisa arquivos Java para complexidade cognitiva, literais duplicados e imports possivelmente não utilizados. Não modifica o código.",
				"Auditar projeto", this::showAuditor);
		content.getChildren().setAll(normalizationCard, auditCard);
	}

	/**
	 * Constrói um cartão reutilizável de conteúdo com título, descrição e botão que
	 * executa a ação fornecida.
	 * 
	 * @param title       valor utilizado pela operação conforme o papel indicado
	 *                    pelo parâmetro
	 * @param description valor utilizado pela operação conforme o papel indicado
	 *                    pelo parâmetro
	 * @param buttonText  valor utilizado pela operação conforme o papel indicado
	 *                    pelo parâmetro
	 * @param action      valor utilizado pela operação conforme o papel indicado
	 *                    pelo parâmetro
	 * @return resultado produzido pela operação
	 */

	private VBox card(String title, String description, String buttonText, Runnable action) {
		VBox card = new VBox(14);
		card.setPadding(new Insets(24));
		card.setMaxWidth(760);
		card.setStyle(
				"-fx-background-color: white; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12;");
		Label heading = new Label(title);
		heading.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #132238;");
		Label body = new Label(description);
		body.setWrapText(true);
		body.setStyle("-fx-text-fill: #536579; -fx-font-size: 14px;");
		Button button = new Button(buttonText);
		button.setOnAction(_ -> action.run());
		button.setStyle(
				"-fx-background-color: #246bfd; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 18; -fx-background-radius: 7;");
		card.getChildren().addAll(heading, body, button);
		return card;
	}

	/**
	 * Prepara os controles para escolher a raiz do projeto e iniciar a normalização
	 * após confirmação explícita do usuário.
	 */

	private void showNormalizer() {
		pageTitle.setText("Normalizar projeto");
		status.setText("Processa arquivos .java e ignora .git, target, .settings, .idea e .mvn.");
		directoryField.setEditable(false);
		directoryField.setPromptText("Selecione o diretório raiz do projeto");
		directoryField.setPrefWidth(600);
		Button browse = new Button("Selecionar pasta…");
		browse.setOnAction(_ -> chooseDirectory());
		HBox directoryRow = new HBox(10, directoryField, browse);
		HBox.setHgrow(directoryField, Priority.ALWAYS);
		Button run = primaryButton("Normalizar agora");
		run.setOnAction(_ -> runNormalization(run));
		prepareResults("O resumo da normalização aparecerá aqui.");
		content.getChildren().setAll(new Label("Pasta do projeto"), directoryRow, run, results);
	}

	/**
	 * Prepara a escolha da raiz e o limiar de complexidade para executar a
	 * auditoria estática sem escrita nos fontes.
	 */

	private void showAuditor() {
		pageTitle.setText("Auditar projeto");
		status.setText(
				"Auditoria estática somente leitura. Imports com curinga e uso de imports são avaliados por heurística.");
		directoryField.setEditable(false);
		directoryField.setPromptText("Selecione o diretório raiz do projeto");
		Button browse = new Button("Selecionar pasta…");
		browse.setOnAction(_ -> chooseDirectory());
		HBox directoryRow = new HBox(10, directoryField, browse);
		HBox.setHgrow(directoryField, Priority.ALWAYS);

		thresholdField.setPrefColumnCount(5);
		thresholdField.setPromptText("15");
		HBox thresholdRow = new HBox(10, new Label("Limiar de complexidade cognitiva:"), thresholdField);
		thresholdRow.setAlignment(Pos.CENTER_LEFT);

		Button run = primaryButton("Auditar agora");
		run.setOnAction(_ -> runAudit(run));
		prepareResults("Os achados por arquivo aparecerão aqui.");
		content.getChildren().setAll(new Label("Pasta do projeto"), directoryRow, thresholdRow, run, results);
	}

	/**
	 * Cria um botão de ação primária com destaque visual padronizado.
	 * 
	 * @param text valor utilizado pela operação conforme o papel indicado pelo
	 *             parâmetro
	 * @return resultado produzido pela operação
	 */

	private Button primaryButton(String text) {
		Button button = new Button(text);
		button.setStyle(
				"-fx-background-color: #246bfd; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 18; -fx-background-radius: 7;");
		return button;
	}

	/**
	 * Configura a área de saída para texto longo e expansão vertical, apresentando
	 * a mensagem orientativa enquanto não há resultado.
	 * 
	 * @param prompt valor utilizado pela operação conforme o papel indicado pelo
	 *               parâmetro
	 */

	private void prepareResults(String prompt) {
		results.setEditable(false);
		results.setWrapText(true);
		results.setPrefRowCount(12);
		results.setPromptText(prompt);
		VBox.setVgrow(results, Priority.ALWAYS);
	}

	/**
	 * Abre um seletor de diretório associado à janela atual; ao selecionar uma
	 * pasta, atualiza o caminho escolhido e limpa resultados antigos.
	 */

	private void chooseDirectory() {
		DirectoryChooser chooser = new DirectoryChooser();
		chooser.setTitle("Escolher diretório do projeto Java");
		Window owner = root.getScene() == null ? null : root.getScene().getWindow();
		File selected = chooser.showDialog(owner);
		if (selected != null) {
			selectedDirectory = selected.toPath();
			directoryField.setText(selectedDirectory.toString());
			results.clear();
		}
	}

	/**
	 * Valida que uma pasta foi selecionada, pede confirmação antes da gravação,
	 * executa o serviço fora da thread gráfica e atualiza estado e relatório na
	 * conclusão.
	 * 
	 * @param runButton valor utilizado pela operação conforme o papel indicado pelo
	 *                  parâmetro
	 */

	private void runNormalization(Button runButton) {
		if (selectedDirectory == null) {
			showWarning("Selecione primeiro o diretório raiz do projeto.");
			return;
		}
		Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
				"Os arquivos .java alterados serão gravados diretamente. Deseja continuar?", ButtonType.CANCEL,
				ButtonType.OK);
		confirmation.setHeaderText("Confirmar normalização");
		if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK)
			return;

		runButton.setDisable(true);
		status.setText("Normalização em andamento…");
		Task<NormalizationReport> task = new Task<>() {
			/**
			 * Executa a operação call no contexto desta classe, aplicando as validações e
			 * preservando as invariantes do componente.
			 * 
			 * @return resultado produzido pela operação
			 * @throws Exception quando a operação não pode concluir a tarefa solicitada
			 */
			@Override
			protected NormalizationReport call() throws Exception {
				NormalizationReport report = normalizationService.normalize(selectedDirectory);
				historyRepository.save(report);
				return report;
			}
		};
		task.setOnSucceeded(_ -> {
			runButton.setDisable(false);
			NormalizationReport report = task.getValue();
			status.setText("Execução concluída — " + report.getChangedCount() + " arquivo(s) alterado(s).");
			results.setText(formatReport(report));
		});
		task.setOnFailed(_ -> {
			runButton.setDisable(false);
			status.setText("Não foi possível concluir a execução.");
			Throwable error = task.getException();
			results.setText(error == null ? "Erro desconhecido." : error.getMessage());
		});
		startTask(task, "project-normalizer");
	}

	/**
	 * Valida pasta e limiar, executa a auditoria em tarefa de fundo e apresenta
	 * contagens e achados sem modificar os fontes.
	 * 
	 * @param runButton valor utilizado pela operação conforme o papel indicado pelo
	 *                  parâmetro
	 */

	private void runAudit(Button runButton) {
		if (selectedDirectory == null) {
			showWarning("Selecione primeiro o diretório raiz do projeto.");
			return;
		}
		final int threshold;
		try {
			threshold = Integer.parseInt(thresholdField.getText().trim());
			if (threshold < 0)
				throw new NumberFormatException();
		} catch (NumberFormatException exception) {
			showWarning("Informe um limiar inteiro maior ou igual a zero.");
			return;
		}

		runButton.setDisable(true);
		status.setText("Auditoria estática em andamento…");
		Task<AuditProjectReport> task = new Task<>() {
			/**
			 * Executa a operação call no contexto desta classe, aplicando as validações e
			 * preservando as invariantes do componente.
			 * 
			 * @return resultado produzido pela operação
			 * @throws Exception quando a operação não pode concluir a tarefa solicitada
			 */
			@Override
			protected AuditProjectReport call() throws Exception {
				return auditService.audit(selectedDirectory, threshold);
			}
		};
		task.setOnSucceeded(_ -> {
			runButton.setDisable(false);
			AuditProjectReport report = task.getValue();
			status.setText(
					"Auditoria concluída — " + report.scannedFiles() + " arquivo(s), " + report.filesWithFindings()
							+ " com achados, " + report.filesWithParseErrors() + " com erro(s) de sintaxe.");
			results.setText(formatAuditReport(report));
		});
		task.setOnFailed(_ -> {
			runButton.setDisable(false);
			status.setText("Não foi possível concluir a auditoria.");
			Throwable error = task.getException();
			results.setText(error == null ? "Erro desconhecido." : error.getMessage());
		});
		startTask(task, "project-auditor");
	}

	/**
	 * Executa a tarefa JavaFX em uma thread daemon dedicada para manter a interface
	 * responsiva e permitir que a JVM encerre sem aguardar a thread.
	 * 
	 * @param task valor utilizado pela operação conforme o papel indicado pelo
	 *             parâmetro
	 * @param name valor utilizado pela operação conforme o papel indicado pelo
	 *             parâmetro
	 */

	private void startTask(Task<?> task, String name) {
		Thread worker = new Thread(task, name);
		worker.setDaemon(true);
		worker.start();
	}

	/**
	 * Apresenta um alerta modal de aviso com a mensagem de validação fornecida.
	 * 
	 * @param message valor utilizado pela operação conforme o papel indicado pelo
	 *                parâmetro
	 */

	private void showWarning(String message) {
		new Alert(Alert.AlertType.WARNING, message, ButtonType.OK).showAndWait();
	}

	/**
	 * Formata as contagens, arquivos alterados e erros de uma execução para
	 * apresentação na área de resultados.
	 * 
	 * @param report valor utilizado pela operação conforme o papel indicado pelo
	 *               parâmetro
	 * @return resultado produzido pela operação
	 */

	private String formatReport(NormalizationReport report) {
		StringBuilder text = new StringBuilder("Arquivos Java analisados: ").append(report.getScannedFiles())
				.append("\nArquivos alterados: ").append(report.getChangedCount()).append("\n\nAlterados:");
		if (report.getChangedFiles().isEmpty())
			text.append("\n  Nenhum arquivo precisou de alteração.");
		else
			report.getChangedFiles().stream().sorted().forEach(file -> text.append("\n  • ").append(file));
		if (!report.getErrors().isEmpty()) {
			text.append("\n\nArquivos com erro:");
			report.getErrors().forEach(error -> text.append("\n  • ").append(error));
		}
		return text.toString();
	}

	/**
	 * Formata estatísticas, relatórios por arquivo, erros e prompt de revisão
	 * assistida para apresentar o resultado completo da auditoria.
	 * 
	 * @param report valor utilizado pela operação conforme o papel indicado pelo
	 *               parâmetro
	 * @return resultado produzido pela operação
	 */

	private String formatAuditReport(AuditProjectReport report) {
		StringBuilder text = new StringBuilder("Projeto: ").append(report.projectRoot())
				.append("\nArquivos Java analisados: ").append(report.scannedFiles()).append("\nArquivos com achados: ")
				.append(report.filesWithFindings()).append("\nArquivos com erros de sintaxe: ")
				.append(report.filesWithParseErrors()).append("\nLimiar de complexidade: ").append(report.threshold())
				.append("\n");
		if (report.fileReports().isEmpty())
			text.append("\nNenhum arquivo .java encontrado.");
		for (var file : report.fileReports())
			text.append("\n\n").append(file.report());
		if (!report.errors().isEmpty()) {
			text.append("\n\nARQUIVOS NÃO ANALISADOS");
			report.errors().forEach(error -> text.append("\n  • ").append(error));
		}
		text.append("\n\nPROMPT SUGERIDO PARA IA\n").append(
				"Revise os arquivos-fonte e este relatório de auditoria. Para cada achado, confirme se é real antes de propor mudanças. ")
				.append("Reduza métodos acima do limiar extraindo funções pequenas com nomes claros, mantendo comportamento e APIs; ")
				.append("consolide literais repetidos em constantes apenas quando isso melhorar a manutenção; remova imports somente após confirmar que não são usados. ")
				.append("Não faça alterações em massa nem mude mensagens ou regras de negócio sem necessidade. Implemente apenas correções justificadas, ")
				.append("adicione ou ajuste testes e execute mvn test; ao final liste arquivos alterados, justificativas e resultados dos testes. ")
				.append("Trate imports não utilizados como heurística e sinalize falsos positivos, sem removê-los automaticamente.");
		return text.toString();
	}

	/**
	 * Apresenta identificação do produto, versão, desenvolvedor responsável e
	 * esclarecimento sobre o uso de IA no desenvolvimento e na execução local.
	 */

	private void showAbout() {
		pageTitle.setText("Sobre");
		status.setText("Informações sobre a aplicação, seu desenvolvedor e o uso de inteligência artificial.");

		VBox aboutCard = new VBox(18);
		aboutCard.setPadding(new Insets(26));
		aboutCard.setMaxWidth(760);
		aboutCard.setStyle(
				"-fx-background-color: white; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12;");

		Label appHeading = new Label("NAJA - Normalizador e auditor java");
		appHeading.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #132238;");
		Label appInfo = new Label(
				"Versão 1.0.0\nAplicação desktop para normalização seletiva e auditoria estática de projetos Java.");
		appInfo.setWrapText(true);
		appInfo.setStyle("-fx-text-fill: #536579; -fx-font-size: 14px;");

		Label developerHeading = new Label("Desenvolvedor responsável");
		developerHeading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #132238;");
		Label developerInfo = new Label("William Lima\nwwlima@gmail.com");
		developerInfo.setStyle("-fx-text-fill: #536579; -fx-font-size: 14px;");

		Label aiHeading = new Label("Inteligência artificial");
		aiHeading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #132238;");
		Label aiInfo = new Label(
				"Mago, assistente de IA da Inner AI, foi utilizado como apoio no desenvolvimento desta aplicação. "
						+ "O modelo subjacente pode variar conforme a sessão, por isso não é atribuído aqui um fornecedor ou modelo específico. "
						+ "A aplicação não se conecta a um modelo de IA nem envia código do projeto para serviços de IA; "
						+ "a auditoria e a normalização são executadas localmente.");
		aiInfo.setWrapText(true);
		aiInfo.setStyle("-fx-text-fill: #536579; -fx-font-size: 14px;");

		aboutCard.getChildren().addAll(appHeading, appInfo, new Separator(), developerHeading, developerInfo,
				new Separator(), aiHeading, aiInfo);
		content.getChildren().setAll(aboutCard);
	}

	/**
	 * Consulta as execuções recentes no repositório H2 e preenche uma tabela
	 * JavaFX; informa falhas de consulta no estado da página.
	 */

	private void showHistory() {
		pageTitle.setText("Histórico");
		status.setText("As execuções são mantidas no banco H2 local em ./data/normalizer-db.");
		TableView<RunSummary> table = new TableView<>();
		TableColumn<RunSummary, String> date = new TableColumn<>("Data/hora");
		date.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
				cell.getValue().executedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))));
		TableColumn<RunSummary, String> project = new TableColumn<>("Projeto");
		project.setCellValueFactory(
				cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().projectRoot()));
		TableColumn<RunSummary, Number> scanned = new TableColumn<>("Analisados");
		scanned.setCellValueFactory(
				cell -> new javafx.beans.property.SimpleIntegerProperty(cell.getValue().scannedFiles()));
		TableColumn<RunSummary, Number> changed = new TableColumn<>("Alterados");
		changed.setCellValueFactory(
				cell -> new javafx.beans.property.SimpleIntegerProperty(cell.getValue().changedFiles()));
		TableColumn<RunSummary, Number> errors = new TableColumn<>("Erros");
		errors.setCellValueFactory(
				cell -> new javafx.beans.property.SimpleIntegerProperty(cell.getValue().errorCount()));
		table.getColumns().addAll(date, project, scanned, changed, errors);
		table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
		try {
			List<RunSummary> recent = historyRepository.findRecent(100);
			table.getItems().setAll(recent);
			status.setText("Últimas " + recent.size() + " execuções de normalização salvas localmente.");
		} catch (SQLException exception) {
			status.setText("Falha ao consultar o histórico: " + exception.getMessage());
		}
		content.getChildren().setAll(table);
		VBox.setVgrow(table, Priority.ALWAYS);
	}
}
