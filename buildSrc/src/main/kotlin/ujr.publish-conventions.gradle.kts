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
                url = uri("https://maven.pkg.github.com/gamatron/ultralight2java")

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
            artifactId = project.name.replaceFirst("ultralight-java-", "ultralight2java-")

            pom {
                url.set("https://github.com/gamatron/ultralight2java")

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
                    connection.set("scm:git:https://github.com/gamatron/ultralight2java.git")
                    developerConnection.set("scm:git:ssh://github.com/gamatron/ultralight2java.git")
                    url.set("https://github.com/gamatron/ultralight2java")
                }
            }
        }
    }
}
