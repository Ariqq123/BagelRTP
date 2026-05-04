dependencies {
    implementation(project(":bagelrtp-common"))
    implementation("net.kyori:adventure-text-serializer-legacy:4.17.0")
    compileOnly("com.velocitypowered:velocity-api:3.5.0-SNAPSHOT")
    annotationProcessor("com.velocitypowered:velocity-api:3.5.0-SNAPSHOT")
}

tasks.jar {
    dependsOn(configurations.runtimeClasspath)
    archiveClassifier.set("")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from({
        configurations.runtimeClasspath.get()
            .filter { it.exists() }
            .map { if (it.isDirectory) it else zipTree(it) }
    })
}

tasks.build {
    dependsOn(tasks.jar)
}
