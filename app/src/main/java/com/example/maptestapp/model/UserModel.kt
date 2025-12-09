package com.example.maptestapp.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity("Users")
data class UserModel(
    @PrimaryKey(autoGenerate = true)
    val id: Int,
    val name: String,
    val email: String
)