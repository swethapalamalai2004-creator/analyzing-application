package com.example.data.analysis

import com.example.data.model.DatasetTemplate
import com.example.data.model.ForecastHorizon
import com.example.data.model.Industry

object SampleDatasets {
    val templates: List<DatasetTemplate> = listOf(
        DatasetTemplate(
            id = "retail_2026",
            title = "Retail & E-Commerce Mix",
            subtitle = "6 months · 5 product categories",
            industry = Industry.RETAIL,
            horizon = ForecastHorizon.TWELVE_MONTHS,
            focusQuestion = "Which product category will deliver the strongest revenue growth next year?",
            csvData = """
Month,Category,Revenue,Cost
Jul,Smart Wearables,142000,88000
Jul,Home Decor,98000,66000
Jul,Organic Skincare,76000,39000
Jul,Office Audio,118000,81000
Jul,Kitchen Gear,84000,62000
Aug,Smart Wearables,155000,94000
Aug,Home Decor,101000,67000
Aug,Organic Skincare,89000,44000
Aug,Office Audio,115000,80000
Aug,Kitchen Gear,81000,60000
Sep,Smart Wearables,171000,101000
Sep,Home Decor,104000,69000
Sep,Organic Skincare,106000,51000
Sep,Office Audio,112000,79000
Sep,Kitchen Gear,78000,58000
Oct,Smart Wearables,189000,111000
Oct,Home Decor,106000,70000
Oct,Organic Skincare,125000,59000
Oct,Office Audio,109000,78000
Oct,Kitchen Gear,74000,56000
Nov,Smart Wearables,214000,124000
Nov,Home Decor,112000,74000
Nov,Organic Skincare,148000,68000
Nov,Office Audio,106000,77000
Nov,Kitchen Gear,72000,55000
Dec,Smart Wearables,248000,141000
Dec,Home Decor,116000,76000
Dec,Organic Skincare,174000,78000
Dec,Office Audio,102000,76000
Dec,Kitchen Gear,69000,54000
            """.trimIndent()
        ),
        DatasetTemplate(
            id = "saas_mrr",
            title = "SaaS Growth Tiers",
            subtitle = "4 quarters · Plan revenue & cost",
            industry = Industry.SAAS,
            horizon = ForecastHorizon.TWELVE_MONTHS,
            focusQuestion = "Should we prioritize Enterprise, AI Add-ons, or SMB self-serve?",
            csvData = """
Quarter,Segment,MRR,Cost
Q1,Enterprise Cloud,62000,29000
Q1,AI Copilot Add-on,18000,7000
Q1,Pro Team Plan,48000,21000
Q1,Legacy On-Prem,54000,36000
Q2,Enterprise Cloud,74000,33000
Q2,AI Copilot Add-on,29000,10000
Q2,Pro Team Plan,53000,22000
Q2,Legacy On-Prem,49000,35000
Q3,Enterprise Cloud,88000,38000
Q3,AI Copilot Add-on,47000,15000
Q3,Pro Team Plan,57000,24000
Q3,Legacy On-Prem,43000,33000
Q4,Enterprise Cloud,105000,44000
Q4,AI Copilot Add-on,72000,22000
Q4,Pro Team Plan,61000,25000
Q4,Legacy On-Prem,38000,31000
            """.trimIndent()
        ),
        DatasetTemplate(
            id = "cafe_branches",
            title = "Café Branch Performance",
            subtitle = "5 months · 4 city outlets",
            industry = Industry.FOOD,
            horizon = ForecastHorizon.SIX_MONTHS,
            focusQuestion = "Which branch and menu channel deserve expansion capital?",
            csvData = """
Month,Branch,Revenue,Cost
Aug,OMR Tech Park,185000,118000
Aug,T Nagar Flagship,210000,145000
Aug,Adyar Express,94000,61000
Aug,Velachery Mall,132000,98000
Sep,OMR Tech Park,198000,124000
Sep,T Nagar Flagship,215000,148000
Sep,Adyar Express,112000,69000
Sep,Velachery Mall,129000,97000
Oct,OMR Tech Park,221000,136000
Oct,T Nagar Flagship,218000,151000
Oct,Adyar Express,134000,79000
Oct,Velachery Mall,124000,95000
Nov,OMR Tech Park,244000,148000
Nov,T Nagar Flagship,222000,154000
Nov,Adyar Express,158000,91000
Nov,Velachery Mall,120000,93000
Dec,OMR Tech Park,276000,165000
Dec,T Nagar Flagship,229000,159000
Dec,Adyar Express,184000,104000
Dec,Velachery Mall,116000,92000
            """.trimIndent()
        ),
        DatasetTemplate(
            id = "healthcare_services",
            title = "Clinic Service Lines",
            subtitle = "Wide table · Q1 to Q4 revenue",
            industry = Industry.HEALTHCARE,
            horizon = ForecastHorizon.TWELVE_MONTHS,
            focusQuestion = "Which clinical service lines show the strongest future demand?",
            csvData = """
Service,Q1,Q2,Q3,Q4
Preventive Diagnostics,145000,168000,192000,224000
Teleconsultation,62000,79000,104000,136000
Dental Care,112000,115000,118000,121000
General OPD,198000,194000,191000,188000
Physiotherapy,74000,86000,98000,115000
            """.trimIndent()
        )
    )

    fun forIndustry(industry: Industry): DatasetTemplate {
        return templates.firstOrNull { it.industry == industry } ?: templates.first()
    }
}
