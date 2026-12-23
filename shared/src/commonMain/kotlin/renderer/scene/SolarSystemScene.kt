package renderer.scene

import renderer.classifications.Buildable
import renderer.classifications.Drawable
import renderer.classifications.Renderable
import renderer.classifications.Updatable
import renderer.core.Camera
import renderer.core.Light
import renderer.entity.Planet
import renderer.entity.PlanetRing
import renderer.entity.Ship
import renderer.entity.Star
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import renderer.graphics.Color
import renderer.utility.Rng

class SolarSystemScene(private val pov: Camera): Buildable {
    override fun build(
            renderables: MutableList<Renderable>,
            updatables: MutableList<Updatable>,
            drawables: MutableList<Drawable>,
            lights: MutableList<Light>
    ) {
        pov.pos = Vector3(0.0, 20.0, -150.0)
        // Per-second rates reflect the single update pass per frame (Q1 resolved in S8).
        pov.speed = 80.0

        val shipMesh = Mesh3D.loadOBJ("ship.obj")
        shipMesh.scale = 0.3
        shipMesh.color = Color(200, 200, 210)
        val ship = Ship(shipMesh, pov)
        renderables.add(shipMesh)
        updatables.add(ship)

        val sunMesh = Mesh3D.loadOBJ("low_poly_sphere.obj")
        sunMesh.scale = 20.0
        sunMesh.color = Color(255, 255, 240)
        sunMesh.emissive = true
        sunMesh.varyShading(0.02)
        sunMesh.axis = Vector3(0.0, 0.999, 0.045).normalize()
        val sun = Star(sunMesh)
        sun.rotSpeed = -0.4
        renderables.add(sunMesh)
        updatables.add(sun)
        lights.add(Light.createPointLight(sunMesh.pos, 800.0, sunMesh.color, 1.5))
        lights.add(Light.createAmbientLight(sunMesh.color, 0.1))

        val earth = createPlanet(
            sunMesh.pos, Vector3(0.0, 0.917, 0.398),
            0.5, 0.6, 3.0, 80.0, Color(70, 110, 180)
        )
        renderables.add(earth.mesh)
        updatables.add(earth)

        val mercury = createPlanet(
            sunMesh.pos, Vector3(0.01, 0.9999, 0.0),
            0.8, 0.2, 1.2, 40.0, Color(120, 120, 120)
        )
        renderables.add(mercury.mesh)
        updatables.add(mercury)

        val venus = createPlanet(
            sunMesh.pos, Vector3(0.0, -1.0, 0.02),
            0.6, -0.3, 2.8, 60.0, Color(230, 210, 170)
        )
        renderables.add(venus.mesh)
        updatables.add(venus)

        val mars = createPlanet(
            sunMesh.pos, Vector3(0.0, 0.89, 0.455),
            0.4, 0.56, 1.6, 105.0, Color(190, 90, 60)
        )
        renderables.add(mars.mesh)
        updatables.add(mars)

        val jupiter = createPlanet(
            sunMesh.pos, Vector3(0.0, 0.99, 0.14),
            0.25, 1.2, 8.0, 150.0, Color(215, 165, 120)
        )
        renderables.add(jupiter.mesh)
        updatables.add(jupiter)

        val saturn = createPlanet(
            sunMesh.pos, Vector3(0.0, 0.87, 0.49),
            0.2, 1.1, 7.0, 200.0, Color(235, 215, 160)
        )
        renderables.add(saturn.mesh)
        updatables.add(saturn)

        val ringMesh = Mesh3D.loadOBJ("planet_ring.obj")
        ringMesh.color = Color(195, 185, 165)
        val ring = PlanetRing(ringMesh, saturn)
        renderables.add(ringMesh)
        updatables.add(ring)

        val uranus = createPlanet(
            sunMesh.pos, Vector3(0.99, 0.05, 0.0),
            0.15, 0.8, 5.5, 260.0, Color(170, 220, 225)
        )
        renderables.add(uranus.mesh)
        updatables.add(uranus)

        val neptune = createPlanet(
            sunMesh.pos, Vector3(0.0, 0.94, 0.34),
            0.1225, 0.9, 5.2, 320.0, Color(60, 90, 160)
        )
        renderables.add(neptune.mesh)
        updatables.add(neptune)

        createBackgroundStars(100, renderables)
    }

    private fun createPlanet(
            center: Vector3,
            rotAxis: Vector3,
            revSpeed: Double,
            rotSpeed: Double,
            scale: Double,
            dist: Double,
            color: Color
    ): Planet {
        val mesh = Mesh3D.loadOBJ("low_poly_sphere.obj")
        mesh.scale = scale
        mesh.color = color
        mesh.axis = rotAxis.normalize()
        val planet = Planet(mesh, center, dist)
        planet.revSpeed = revSpeed
        planet.rotSpeed = rotSpeed
        return planet
    }

    private fun createBackgroundStars(count: Int, renderables: MutableList<Renderable>) {
        val minDist = 8000.0
        val maxDist = 16000.0
        val minScale = 8.0
        val maxScale = 32.0
        val colors = arrayOf(
            Color(245, 245, 245),
            Color(255, 248, 235),
            Color(255, 240, 215),
            Color(255, 220, 190),
            Color(255, 200, 190),
            Color(230, 240, 255),
            Color(215, 230, 255),
            Color(220, 245, 245),
            Color(235, 240, 245),
            Color(240, 230, 220)
        )
        val template = Mesh3D.loadOBJ("low_poly_sphere.obj")
        repeat(count) {
            val dist = Rng.random.nextDouble(minDist, maxDist)
            val star = Mesh3D(randomDirection()*dist, template.tris)
            star.scale = Rng.random.nextDouble(minScale, maxScale)
            star.color = colors[Rng.random.nextInt(colors.size)]
            star.emissive = true
            renderables.add(star)
        }
    }

    private fun randomDirection(): Vector3 {
        var v: Vector3
        do {
            v = Vector3(
                Rng.random.nextDouble(-1.0, 1.0),
                Rng.random.nextDouble(-1.0, 1.0),
                Rng.random.nextDouble(-1.0, 1.0)
            )
        } while (v.length() !in 0.01..1.0)
        return v.normalize()
    }
}