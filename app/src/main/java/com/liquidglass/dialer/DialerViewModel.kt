package com.liquidglass.dialer

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liquidglass.dialer.data.CallLogEntry
import com.liquidglass.dialer.data.Contact
import com.liquidglass.dialer.data.Perms
import com.liquidglass.dialer.data.Repos
import com.liquidglass.dialer.data.SimAccount
import com.liquidglass.dialer.data.SimUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DialerViewModel(app: Application) : AndroidViewModel(app) {

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _calls = MutableStateFlow<List<CallLogEntry>>(emptyList())
    val calls: StateFlow<List<CallLogEntry>> = _calls.asStateFlow()

    private val _sims = MutableStateFlow<List<SimAccount>>(emptyList())
    val sims: StateFlow<List<SimAccount>> = _sims.asStateFlow()

    private var job: Job? = null
    private var observing = false

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refresh()
        }
    }

    private fun ensureObservers() {
        if (observing) return
        val app = getApplication<Application>()
        if (!Perms.coreGranted(app)) return
        try {
            val cr = app.contentResolver
            cr.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer)
            cr.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, observer)
            observing = true
        } catch (e: SecurityException) {
            // зарегистрируем позже
        }
    }

    fun refresh() {
        ensureObservers()
        job?.cancel()
        job = viewModelScope.launch {
            delay(120)
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                val s = SimUtils.getSims(app)
                val c = Repos.loadContacts(app)
                val l = Repos.loadCalls(app, c)
                Triple(s, c, l)
            }
            _sims.value = result.first
            _contacts.value = result.second
            _calls.value = result.third
        }
    }

    override fun onCleared() {
        try {
            getApplication<Application>().contentResolver.unregisterContentObserver(observer)
        } catch (e: Exception) {
            // ignore
        }
        super.onCleared()
    }
}
