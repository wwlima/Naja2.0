package br.com.wwlima.naja.app;

import br.com.wwlima.naja.NormalizadorSpringConfiguration;
import br.com.wwlima.naja.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.StageStyle;
import javafx.stage.Stage;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ponto de entrada JavaFX da aplicação NAJA. Apresenta a tela de abertura enquanto prepara os serviços Spring, cria a janela principal com ícone e encerra corretamente o contexto ao fechar a aplicação.
 */
public class NormalizadorApplication extends Application {
    private ConfigurableApplicationContext springContext;
/**
 * Exibe a tela de abertura, inicia o contexto Spring sem servidor web, configura ícone, título, dimensões e conteúdo da janela principal; fecha a abertura mesmo se a inicialização falhar.
 * @param stage valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @throws Exception quando a operação não pode concluir a tarefa solicitada
 */

    @Override
    public void start(Stage stage) throws Exception {
        Stage splash = createSplash();
        splash.show();
        try {
            Files.createDirectories(Path.of(System.getProperty("user.home"), ".naja", "data"));
            springContext = new SpringApplicationBuilder(NormalizadorSpringConfiguration.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run(getParameters().getRaw().toArray(String[]::new));

            MainView view = springContext.getBean(MainView.class);
            stage.setTitle("NAJA - Normalizador e auditor Java");
            stage.getIcons().add(new Image(NormalizadorApplication.class.getResource("/images/naja-icon.png").toExternalForm()));
            stage.setMinWidth(920);
            stage.setMinHeight(620);
            stage.setScene(new Scene(view.getRoot(), 1120, 760));
            stage.show();
        } finally {
            splash.close();
        }
    }
/**
 * Monta uma janela de abertura sem decoração com a marca NAJA e uma indicação de inicialização, centralizada antes da exibição da interface principal.
 * @return resultado produzido pela operação
 */

    private Stage createSplash() {
        Stage splash = new Stage(StageStyle.UNDECORATED);
        ImageView logo = new ImageView(new Image(
                NormalizadorApplication.class.getResource("/images/naja-logo.png").toExternalForm()));
        logo.setFitWidth(610);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        Label loading = new Label("Iniciando aplicação…");
        loading.setStyle("-fx-text-fill: #536579; -fx-font-size: 14px;");
        VBox layout = new VBox(16, logo, loading);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color: #ffffff; -fx-border-color: #d9e2ec; -fx-border-width: 1;");
        splash.setScene(new Scene(layout, 680, 330));
        splash.centerOnScreen();
        return splash;
    }
/**
 * Fecha o contexto Spring quando o ciclo de vida JavaFX encerra, liberando conexões e recursos associados aos beans.
 */

    @Override
    public void stop() {
        if (springContext != null) {
            springContext.close();
        }
    }
/**
 * Inicia o ciclo de vida JavaFX e encaminha os argumentos recebidos para a aplicação.
 * @param args valor utilizado pela operação conforme o papel indicado pelo parâmetro
 */

    public static void main(String[] args) {
        launch(args);
    }
}
