package com.example.drone


                                val touchX = change.position.x - centerX
                                val touchY = change.position.y - centerY

                                val distance = sqrt(touchX.pow(2) + touchY.pow(2))

                                val normalizedX: Float
                                val normalizedY: Float

                                if (distance > maxRadius) {
                                    val ratio = maxRadius / distance
                                    normalizedX = (touchX * ratio) / maxRadius
                                    normalizedY = (touchY * ratio) / maxRadius
                                } else {
                                    normalizedX = touchX / maxRadius
                                    normalizedY = touchY / maxRadius
                                }

                                onPositionChange(normalizedX, normalizedY)
                            }
                        )
                    }
            ) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f

                // Outer circle (boundary)
                drawCircle(
                    color = Color(0xFF424242),
                    radius = maxRadius,
                    center = Offset(centerX, centerY)
                )

                // Inner circle (stick)
                val stickX = centerX + (position.x * maxRadius)
                val stickY = centerY + (position.y * maxRadius)

                drawCircle(
                    color = Color(0xFF2196F3),
                    radius = 40f,
                    center = Offset(stickX, stickY)
                )
            }
        }

        Text(
            text = "X: ${"%.2f".format(position.x)} Y: ${"%.2f".format(position.y)}",
            color = Color.White,
            style = MaterialTheme.typography.bodySmall
        )
    }
}