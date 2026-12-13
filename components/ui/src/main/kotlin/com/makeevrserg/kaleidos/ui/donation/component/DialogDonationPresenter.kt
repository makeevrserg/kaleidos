package com.makeevrserg.kaleidos.ui.donation.component

import com.intellij.openapi.project.Project
import com.makeevrserg.kaleidos.ui.donation.api.DonationPresenter
import com.makeevrserg.kaleidos.ui.donation.gui.DonationDialog
import com.makeevrserg.kaleidos.ui.donation.theme.DonationCatalog
import com.makeevrserg.kaleidos.ui.donation.theme.DonationTexts

/** Every call builds a fresh dialog: a [DialogWrapper][com.intellij.openapi.ui.DialogWrapper] is shown once. */
internal class DialogDonationPresenter(
    private val project: Project,
    private val texts: DonationTexts,
    private val catalog: DonationCatalog
) : DonationPresenter {

    override fun showDonation() {
        DonationDialog(
            project = project,
            texts = texts,
            catalog = catalog
        ).show()
    }
}
