package com.marantech.maranai.integrations;

import com.marantech.maranai.data.Models.AppIntegration;

import java.util.ArrayList;
import java.util.List;

/**
 * Modular catalog of all 25 supported Connect Hub integrations across
 * Social, Google, Productivity, Entertainment, and India Services.
 * Uses honest auth modes: TOKEN_API (real HTTP verification), OAUTH2_GUIDE, or APP_LAUNCH_SHARE.
 */
public final class IntegrationCatalog {

    public static final String CAT_ALL = "ALL";
    public static final String CAT_SOCIAL = "SOCIAL";
    public static final String CAT_GOOGLE = "GOOGLE";
    public static final String CAT_PRODUCTIVITY = "PRODUCTIVITY";
    public static final String CAT_ENTERTAINMENT = "ENTERTAINMENT";
    public static final String CAT_INDIA = "INDIA";

    public static List<AppIntegration> createCatalog() {
        List<AppIntegration> list = new ArrayList<>();

        // SOCIAL
        list.add(new AppIntegration("instagram", "Instagram", CAT_SOCIAL,
                new String[]{"com.instagram.android"},
                "https://www.instagram.com/", "https://developers.facebook.com/docs/instagram-api/",
                "APP_LAUNCH_SHARE", null,
                "App launch and Android share support. Official Instagram Graph API requires Meta Business OAuth.",
                "Launch • Share • Web", "#E1306C"));
        list.add(new AppIntegration("whatsapp_business", "WhatsApp Business", CAT_SOCIAL,
                new String[]{"com.whatsapp.w4b", "com.whatsapp"},
                "https://business.whatsapp.com/", "https://developers.facebook.com/docs/whatsapp/cloud-api/",
                "APP_LAUNCH_SHARE", null,
                "Launch WhatsApp Business and share drafts with confirmation. Official Cloud API requires Meta Business setup.",
                "Launch • Draft Share", "#25D366"));
        list.add(new AppIntegration("telegram", "Telegram", CAT_SOCIAL,
                new String[]{"org.telegram.messenger"},
                "https://web.telegram.org/", "https://core.telegram.org/bots/api",
                "TOKEN_API", "https://api.telegram.org/bot%TOKEN%/getMe",
                "Verify a Telegram Bot Token via official Bot API getMe, plus launch and share.",
                "Bot Token API • Launch • Share", "#26A5E4"));
        list.add(new AppIntegration("discord", "Discord", CAT_SOCIAL,
                new String[]{"com.discord"},
                "https://discord.com/app", "https://discord.com/developers/docs/intro",
                "TOKEN_API", "https://discord.com/api/v10/users/@me",
                "Verify a Discord Bot Token via official REST API, plus launch and share.",
                "Bot Token API • Launch • Share", "#5865F2"));

        // GOOGLE
        list.add(new AppIntegration("gmail", "Gmail", CAT_GOOGLE,
                new String[]{"com.google.android.gm"},
                "https://mail.google.com/", "https://developers.google.com/gmail/api",
                "OAUTH2_GUIDE", null,
                "Launch Gmail and share drafts. Full inbox API requires Google Cloud OAuth 2.0 client setup.",
                "Launch • Draft • OAuth Guide", "#EA4335"));
        list.add(new AppIntegration("google_calendar", "Calendar", CAT_GOOGLE,
                new String[]{"com.google.android.calendar"},
                "https://calendar.google.com/", "https://developers.google.com/calendar/api",
                "OAUTH2_GUIDE", null,
                "Launch Calendar and schedule local reminders. Full sync uses official Calendar API / permissions.",
                "Launch • Reminders • OAuth Guide", "#4285F4"));
        list.add(new AppIntegration("google_drive", "Drive", CAT_GOOGLE,
                new String[]{"com.google.android.apps.docs"},
                "https://drive.google.com/", "https://developers.google.com/drive/api",
                "OAUTH2_GUIDE", null,
                "Launch Drive and manage selected files via Android SAF picker.",
                "Launch • SAF Picker • OAuth Guide", "#0F9D58"));
        list.add(new AppIntegration("google_maps", "Maps", CAT_GOOGLE,
                new String[]{"com.google.android.apps.maps"},
                "https://maps.google.com/", "https://developers.google.com/maps",
                "APP_LAUNCH_SHARE", null,
                "Open Google Maps for navigation and share places securely.",
                "Launch • Share • Web", "#34A853"));
        list.add(new AppIntegration("google_photos", "Photos", CAT_GOOGLE,
                new String[]{"com.google.android.apps.photos"},
                "https://photos.google.com/", "https://developers.google.com/photos",
                "APP_LAUNCH_SHARE", null,
                "Launch Google Photos without requesting broad storage access.",
                "Launch • Share • Web", "#FBBC04"));
        list.add(new AppIntegration("youtube", "YouTube", CAT_GOOGLE,
                new String[]{"com.google.android.youtube"},
                "https://www.youtube.com/", "https://developers.google.com/youtube/v3",
                "APP_LAUNCH_SHARE", null,
                "Launch YouTube, share video links, and summarize researched topics.",
                "Launch • Share • Web", "#FF0000"));

        // PRODUCTIVITY
        list.add(new AppIntegration("notion", "Notion", CAT_PRODUCTIVITY,
                new String[]{"notion.id"},
                "https://www.notion.so/", "https://developers.notion.com/reference/intro",
                "TOKEN_API", "https://api.notion.com/v1/users/me",
                "Verify an official Notion Internal Integration Token via /v1/users/me.",
                "API Token • Launch • Share", "#9CA3AF"));
        list.add(new AppIntegration("slack", "Slack", CAT_PRODUCTIVITY,
                new String[]{"com.Slack"},
                "https://app.slack.com/", "https://api.slack.com/web",
                "TOKEN_API", "https://slack.com/api/auth.test",
                "Verify a Slack User/Bot Token via official auth.test endpoint.",
                "API Token • Launch • Share", "#E01E5A"));
        list.add(new AppIntegration("github", "GitHub", CAT_PRODUCTIVITY,
                new String[]{"com.github.android"},
                "https://github.com/", "https://docs.github.com/en/rest",
                "TOKEN_API", "https://api.github.com/user",
                "Verify a GitHub Personal Access Token via official REST /user endpoint.",
                "PAT API • Launch • Share", "#A855F7"));
        list.add(new AppIntegration("google_tasks", "Google Tasks", CAT_PRODUCTIVITY,
                new String[]{"com.google.android.apps.tasks"},
                "https://tasks.google.com/", "https://developers.google.com/tasks",
                "OAUTH2_GUIDE", null,
                "Launch Google Tasks or use MARAN AI's built-in local AI Task Manager.",
                "Launch • Local Tasks • OAuth Guide", "#3B82F6"));

        // ENTERTAINMENT
        list.add(new AppIntegration("spotify", "Spotify", CAT_ENTERTAINMENT,
                new String[]{"com.spotify.music"},
                "https://open.spotify.com/", "https://developer.spotify.com/documentation/web-api",
                "OAUTH2_GUIDE", null,
                "Launch Spotify and share tracks. Playback API requires Spotify OAuth 2.0.",
                "Launch • Share • OAuth Guide", "#1DB954"));
        list.add(new AppIntegration("youtube_music", "YouTube Music", CAT_ENTERTAINMENT,
                new String[]{"com.google.android.apps.youtube.music"},
                "https://music.youtube.com/", "https://developers.google.com/youtube/v3",
                "APP_LAUNCH_SHARE", null,
                "Launch YouTube Music and share playlists or tracks.",
                "Launch • Share • Web", "#FF2E4D"));

        // INDIA SERVICES
        list.add(new AppIntegration("zomato", "Zomato", CAT_INDIA,
                new String[]{"com.application.zomato"},
                "https://www.zomato.com/", "https://www.zomato.com/",
                "APP_LAUNCH_SHARE", null,
                "Quick launch Zomato. Personal checkout API is unavailable—opens app after confirmation.",
                "App Launch • Confirmation Gate", "#E23744"));
        list.add(new AppIntegration("swiggy", "Swiggy", CAT_INDIA,
                new String[]{"in.swiggy.android"},
                "https://www.swiggy.com/", "https://www.swiggy.com/",
                "APP_LAUNCH_SHARE", null,
                "Quick launch Swiggy. Orders are never placed automatically—opens app for checkout.",
                "App Launch • Confirmation Gate", "#FC8019"));
        list.add(new AppIntegration("blinkit", "Blinkit", CAT_INDIA,
                new String[]{"com.grofers.customerapp"},
                "https://blinkit.com/", "https://blinkit.com/",
                "APP_LAUNCH_SHARE", null,
                "Quick launch Blinkit for groceries via safe app launch or web fallback.",
                "App Launch • Web Fallback", "#F8CB46"));
        list.add(new AppIntegration("bigbasket", "BigBasket", CAT_INDIA,
                new String[]{"com.bigbasket.mobileapp"},
                "https://www.bigbasket.com/", "https://www.bigbasket.com/",
                "APP_LAUNCH_SHARE", null,
                "Quick launch BigBasket for grocery orders.",
                "App Launch • Web Fallback", "#84C225"));
        list.add(new AppIntegration("zepto", "Zepto", CAT_INDIA,
                new String[]{"com.zeptoconsumerapp"},
                "https://www.zeptonow.com/", "https://www.zeptonow.com/",
                "APP_LAUNCH_SHARE", null,
                "Quick launch Zepto for fast delivery.",
                "App Launch • Web Fallback", "#8B5CF6"));
        list.add(new AppIntegration("uber", "Uber", CAT_INDIA,
                new String[]{"com.ubercab"},
                "https://m.uber.com/", "https://developer.uber.com/docs",
                "APP_LAUNCH_SHARE", null,
                "Launch Uber for ride booking. Ride requests always require confirmation in the Uber app.",
                "App Launch • Web Fallback", "#64748B"));
        list.add(new AppIntegration("rapido", "Rapido", CAT_INDIA,
                new String[]{"com.rapido.passenger"},
                "https://www.rapido.bike/", "https://www.rapido.bike/",
                "APP_LAUNCH_SHARE", null,
                "Quick launch Rapido for bike/auto/cab rides.",
                "App Launch • Web Fallback", "#F9C935"));
        list.add(new AppIntegration("makemytrip", "MakeMyTrip", CAT_INDIA,
                new String[]{"com.makemytrip"},
                "https://www.makemytrip.com/", "https://www.makemytrip.com/",
                "APP_LAUNCH_SHARE", null,
                "Launch MakeMyTrip for flights, trains, and hotels.",
                "App Launch • Web Fallback", "#EB2226"));
        list.add(new AppIntegration("bookmyshow", "BookMyShow", CAT_INDIA,
                new String[]{"com.bt.bms"},
                "https://in.bookmyshow.com/", "https://in.bookmyshow.com/",
                "APP_LAUNCH_SHARE", null,
                "Launch BookMyShow for movies and live events.",
                "App Launch • Web Fallback", "#DC3558"));

        return list;
    }

    public static AppIntegration findByNameOrId(List<AppIntegration> catalog, String query) {
        if (query == null) return null;
        String q = query.trim().toLowerCase();
        for (AppIntegration item : catalog) {
            if (item.id.equalsIgnoreCase(q) || item.name.equalsIgnoreCase(q)) return item;
        }
        for (AppIntegration item : catalog) {
            if (item.name.toLowerCase().contains(q) || item.id.toLowerCase().contains(q)) return item;
        }
        return null;
    }

    private IntegrationCatalog() {}
}
