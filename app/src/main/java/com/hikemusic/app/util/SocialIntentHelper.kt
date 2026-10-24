package com.hikemusic.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

object SocialIntentHelper {

    fun openInstagramProfile(context: Context, username: String) {
        val appUri = Uri.parse("https://instagram.com/_u/$username")
        val webUri = Uri.parse("https://instagram.com/$username")
        val appIntent = Intent(Intent.ACTION_VIEW, appUri).apply {
            setPackage("com.instagram.android")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(appIntent)
        } catch (e: ActivityNotFoundException) {
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webIntent)
            } catch (t: Throwable) {
                Log.e("HikeMusic", "Failed to launch browser intent for $username", t)
            }
        } catch (t: Throwable) {
            Log.e("HikeMusic", "Failed to launch intent for $username", t)
        }
    }

    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
            Log.e("HikeMusic", "Failed to launch url intent for $url", t)
        }
    }
}
