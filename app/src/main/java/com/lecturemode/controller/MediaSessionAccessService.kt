package com.lecturemode.controller

import android.service.notification.NotificationListenerService

/**
 * Android requires an enabled notification-listener component to enumerate active
 * media sessions with MediaSessionManager.getActiveSessions().
 * This service deliberately does not read, store, or forward notification contents.
 */
class MediaSessionAccessService : NotificationListenerService()
