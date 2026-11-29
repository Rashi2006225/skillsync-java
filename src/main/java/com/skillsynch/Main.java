package com.skillsynch;

import com.skillsynch.config.MongoConfig;
import com.skillsynch.repository.SkillRepository;
import com.skillsynch.ui.Navigator;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("SkillSynch");
        stage.setMinWidth(900);
        stage.setMinHeight(600);

        Navigator.init(stage);
        Navigator.showLogin();
        stage.show();

        // Make sure the master skill list exists (safe to repeat, never creates duplicates)
        Thread seeder = new Thread(() -> {
            try {
                new SkillRepository().seedDefaults();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        seeder.setDaemon(true);
        seeder.start();
    }

    @Override
    public void stop() {
        MongoConfig.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
