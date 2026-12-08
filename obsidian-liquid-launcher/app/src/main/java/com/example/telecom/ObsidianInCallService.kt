package com.example.telecom

import android.content.Intent
import android.os.IBinder
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

class ObsidianInCallService : InCallService() {

    override fun onBind(intent: Intent?): IBinder? {
        CallStateCoordinator.attachService(this)
        return super.onBind(intent)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        CallStateCoordinator.detachService(this)
        return super.onUnbind(intent)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallStateCoordinator.onCallAdded(this, call)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallStateCoordinator.onCallRemoved(this, call)
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        CallStateCoordinator.onAudioStateChanged(audioState)
    }
}
