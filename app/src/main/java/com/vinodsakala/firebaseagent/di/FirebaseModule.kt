package com.vinodsakala.firebaseagent.di

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.functions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = Firebase.auth

    @Provides @Singleton
    fun provideFirestore(): FirebaseFirestore = Firebase.firestore

    @Provides @Singleton
    fun provideStorage(): FirebaseStorage = Firebase.storage

    @Provides @Singleton
    fun provideFunctions(): FirebaseFunctions = Firebase.functions

    @Provides @Singleton @Named("multimodal_chat")
    fun provideChatModel(): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = "gemini-3.5-flash-lite", //gemini-3.5-flash-lite //gemini-3.8-flash
//                tools = listOf(Tool.googleSearch()),
                generationConfig = generationConfig {
                    temperature = 0.7f
                    topP = 0.95f
                    maxOutputTokens = 4096
                }
            )

    @Provides @Singleton @Named("image_editor")
    fun provideImageEditModel(): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = "gemini-nano-banana-3",
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.TEXT, ResponseModality.IMAGE)
                }
            )

    @Provides @Singleton @Named("travel_advisor")
    fun provideTravelAdvisorModel(): GenerativeModel {
        val itinerarySchema = Schema.obj(
            mapOf(
                "destination" to Schema.string("Primary destination name"),
                "summary" to Schema.string("Overview tailored for the group composition"),
                "estimatedBudgetINR" to Schema.integer(
                    description = "Total estimated budget for the group in Indian Rupees (INR) as a positive plain integer (e.g., 22000). Never return 0."
                ),
                "packingTips" to Schema.array(Schema.string()),
                "days" to Schema.array(
                    Schema.obj(
                        mapOf(
                            "dayNumber" to Schema.integer(),
                            "title" to Schema.string(),
                            "morningActivity" to Schema.string(),
                            "afternoonActivity" to Schema.string(),
                            "eveningActivity" to Schema.string(),
                            "kidFriendlyNote" to Schema.string("Specific note for children if count > 0")
                        )
                    )
                )
            )
        )

        return Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = itinerarySchema
                    temperature = 0.5f
                }
            )
    }
}