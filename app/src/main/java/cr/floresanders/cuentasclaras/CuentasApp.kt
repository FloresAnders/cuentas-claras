package cr.floresanders.cuentasclaras

import android.app.Application
import cr.floresanders.cuentasclaras.data.AppDatabase
import cr.floresanders.cuentasclaras.data.CuentasRepository
import cr.floresanders.cuentasclaras.data.SettingsRepository

class CuentasApp : Application() {
    lateinit var repository: CuentasRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = CuentasRepository(AppDatabase.create(this), SettingsRepository(this))
    }
}
