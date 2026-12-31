package com.outlasttrialsstats.discordbot.shared;

public sealed interface ProfileLookup {

    record Found(LinkedProfile profile) implements ProfileLookup {
    }

    record NotLinked() implements ProfileLookup {
    }

    record Failed(String reason) implements ProfileLookup {
    }
}
