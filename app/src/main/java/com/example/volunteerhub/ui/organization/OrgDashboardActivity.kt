package com.example.volunteerhub.ui.organization

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import com.example.volunteerhub.R
import com.example.volunteerhub.auth.AuthUtils
import com.example.volunteerhub.databinding.ActivityOrgDashboardBinding

class OrgDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrgDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrgDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        binding.btnCreateEvent.setOnClickListener {
            startActivity(Intent(this, AddEventActivity::class.java))
        }

        binding.btnManageEvents.setOnClickListener {
            startActivity(Intent(this, EventListActivity::class.java))
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_org_dashboard, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menuOrgProfile -> {
                startActivity(Intent(this, OrgProfileActivity::class.java))
                true
            }
            R.id.menuLogout -> {
                AuthUtils.logout(this)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
