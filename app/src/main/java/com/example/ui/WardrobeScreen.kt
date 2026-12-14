package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.CostumeDefinition
import com.example.data.GameCatalog
import com.example.data.HeroDefinition
import com.example.data.PlayerProfile

@Composable
fun WardrobeScreen(
    profile: PlayerProfile,
    onSelectOrUnlockHero: (HeroDefinition) -> Unit,
    onSelectOrUnlockCostume: (CostumeDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mga Bayani & Porma",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "I-unlock gamit ang naipong Barya!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = "Barya",
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${profile.coins}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Text(
                text = "Piliin ang Bayani",
                style = MaterialTheme.typography.titleLarge
            )

            GameCatalog.heroes.forEach { hero ->
                val isUnlocked = hero.id in profile.unlockedHeroes
                val isEquipped = hero.id == profile.selectedHeroId
                val canAfford = profile.coins >= hero.costCoins

                HeroCard(
                    hero = hero,
                    isUnlocked = isUnlocked,
                    isEquipped = isEquipped,
                    canAfford = canAfford,
                    onClick = { onSelectOrUnlockHero(hero) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Mga Costumes (Kasama ang Katipunero Suit!)",
                style = MaterialTheme.typography.titleLarge
            )

            GameCatalog.costumes.forEach { costume ->
                val isUnlocked = costume.id in profile.unlockedCostumes
                val isEquipped = costume.id == profile.selectedCostumeId
                val canAfford = profile.coins >= costume.costCoins

                CostumeCard(
                    costume = costume,
                    isUnlocked = isUnlocked,
                    isEquipped = isEquipped,
                    canAfford = canAfford,
                    onClick = { onSelectOrUnlockCostume(costume) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HeroCard(
    hero: HeroDefinition,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isEquipped) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(20.dp)
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (hero.portraitRes != null) {
                Image(
                    painter = painterResource(id = hero.portraitRes),
                    contentDescription = hero.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(hero.primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = hero.name,
                        tint = hero.accentColor,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hero.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = hero.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = hero.perkLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Button(
                onClick = onClick,
                enabled = isUnlocked || canAfford,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isEquipped -> MaterialTheme.colorScheme.tertiary
                        isUnlocked -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("hero_btn_${hero.id}")
            ) {
                when {
                    isEquipped -> {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Suot")
                    }
                    isUnlocked -> Text("Gamitin")
                    else -> {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("${hero.costCoins}")
                    }
                }
            }
        }
    }
}

@Composable
private fun CostumeCard(
    costume: CostumeDefinition,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isEquipped) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.tertiary,
                        shape = RoundedCornerShape(20.dp)
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(costume.primaryFabric)
                    .border(3.dp, costume.accentFabric, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Checkroom,
                    contentDescription = costume.name,
                    tint = costume.accentFabric,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = costume.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = costume.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onClick,
                enabled = isUnlocked || canAfford,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isEquipped -> MaterialTheme.colorScheme.tertiary
                        isUnlocked -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("costume_btn_${costume.id}")
            ) {
                when {
                    isEquipped -> {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Suot")
                    }
                    isUnlocked -> Text("Isuot")
                    else -> {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("${costume.costCoins}")
                    }
                }
            }
        }
    }
}
