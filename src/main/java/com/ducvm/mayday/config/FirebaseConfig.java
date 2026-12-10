
package com.ducvm.mayday.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.Map;

@Configuration
public class FirebaseConfig {

	@Bean
	public FirebaseApp firebaseApp(
			@Value("${firebase.project-id}") String projectId
	) throws IOException {

		FirebaseOptions options = FirebaseOptions.builder()
				.setCredentials(
						GoogleCredentials.getApplicationDefault()
				)
				.setProjectId(projectId)
				.build();

		FirebaseApp app = FirebaseApp.initializeApp(options);

		System.out.println("Firebase initialized: " + app.getName());
		System.out.println("Firebase project: " + app.getOptions().getProjectId());

		return app;
	}

	@Bean
	public Firestore firestore(FirebaseApp firebaseApp) {
		return FirestoreClient.getFirestore(firebaseApp);
	}
}

