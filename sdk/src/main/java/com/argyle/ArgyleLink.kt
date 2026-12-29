package com.argyle

import android.content.Context
import java.lang.ref.WeakReference

class ArgyleLink private constructor() {
    companion object {
        const val version = BuildConfig.VERSION_NAME

        internal var config: LinkConfig? = null
            private set

        private var activityRef: WeakReference<WebLinkActivity>? = null
        internal var activity: WebLinkActivity?
            get() = activityRef?.get()
            set(value) {
                activityRef = value?.let { WeakReference(it) }
            }

        fun start(context: Context, config: LinkConfig) {
            if (this.config != null) {
                return
            }
            this.config = config
            try {
                context.startActivity(WebLinkActivity.newIntent(context))
            } catch (e: RuntimeException) {
                this.config = null
                throw e
            }
        }

        fun close() {
            activity?.closeLink()
        }

        internal fun onFinished() {
            config = null
        }
    }
}
