plugins {
    `maven-publish`
}

val buildUsername = System.getenv("BUILD_USERNAME")
val buildToken = System.getenv("BUILD_TOKEN")

publishing {
    repositories {
        if (buildUsername != null && buildToken != null) {
            maven {
                name = "githubPackages"
                url = uri("https://maven.pkg.github.com/gamatron/ultralight-java-with-sdk")

                credentials {
                    username = buildUsername
                    password = buildToken
                }
            }
        } else {
            maven {
                name = "localMaven"
                url = rootProject.layout.buildDirectory.dir("maven-repo").get().asFile.toURI()
            }
        }
    }

    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])

            pom {
                url.set("https://github.com/gamatron/ultralight-java-with-sdk")

                licenses {
                    license {
                        name.set("LGPLv3")
                        url.set("https://www.gnu.org/licenses/lgpl-3.0.en.html")
                        distribution.set("repo")
                    }
                }

                developers {
                    developer {
                        id.set("Janrupf")
                        email.set("business.janrupf@gmail.com")
                    }
                }

                scm {
                    connection.set("scm:git:https://github.com/gamatron/ultralight-java-with-sdk.git")
                    developerConnection.set("scm:git:ssh://github.com/gamatron/ultralight-java-with-sdk.git")
                    url.set("https://github.com/gamatron/ultralight-java-with-sdk")
                }
            }
        }
    }
}
