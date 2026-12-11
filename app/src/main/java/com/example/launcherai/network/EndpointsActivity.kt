package com.example.launcherai.network

import android.os.Bundle
import android.view.LayoutInflater
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.databinding.ActivityEndpointsBinding

class EndpointsActivity : BaseActivity<ActivityEndpointsBinding>() {

    override fun inflateBinding(inflater: LayoutInflater): ActivityEndpointsBinding {
        return ActivityEndpointsBinding.inflate(inflater)
    }

    override fun initView(savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener {
            finish()
        }

        val endpoints = NovaNetworkRepository.discoveredEndpoints
        binding.tvEndpointCount.text = "${endpoints.size} Decompiled Endpoints Traced via REA"

        binding.rvEndpoints.layoutManager = LinearLayoutManager(this)
        binding.rvEndpoints.adapter = EndpointsAdapter(endpoints)
    }
}
