package com.example.pagoflex.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pagoflex.model.EstadoCarga
import com.example.pagoflex.ui.theme.Dimens
import com.example.pagoflex.ui.theme.PagoFlexTheme

@Composable
fun AvisoCarga(
    estado: EstadoCarga,
    alReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (estado) {
        EstadoCarga.Listo -> Unit
        EstadoCarga.Cargando -> Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.espacioGrande),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(Dimens.espacioChico))
            Text(
                text = estado.aviso.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        is EstadoCarga.Error, EstadoCarga.CopiaLocal -> Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.espacioChico)
        ) {
            NotaInfo(texto = estado.aviso.orEmpty())
            if (estado.sePuedeReintentar) {
                BotonSecundario(
                    texto = "Reintentar",
                    onClick = alReintentar,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Claro")
@Preview(showBackground = true, name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AvisoCargaPreview() {
    PagoFlexTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(Dimens.espacioMedio),
                verticalArrangement = Arrangement.spacedBy(Dimens.espacioMedio)
            ) {
                AvisoCarga(estado = EstadoCarga.Cargando, alReintentar = {})
                AvisoCarga(estado = EstadoCarga.Error(), alReintentar = {})
                AvisoCarga(estado = EstadoCarga.CopiaLocal, alReintentar = {})
            }
        }
    }
}
