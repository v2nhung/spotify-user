package com.v2nhung.spotify.users;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.v2nhung")
public class SpotifyUserApplication {

	public static void main(String[] args) {
		SpringApplication.run(SpotifyUserApplication.class, args);
	}

}
