package com.example.autoclicker.presentation.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job

object sharingValues {

     var delayMillis = 2000L
     var intent = "AUTO_CLICK_SEARCH_RESULT"
     var job = Job()
     val scope = CoroutineScope(Dispatchers.Main + job)
      var autoClickJob: Job? = null


}