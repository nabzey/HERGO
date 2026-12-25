-- CreateTable
CREATE TABLE "Favori" (
    "id" SERIAL NOT NULL,
    "idVoyageur" INTEGER NOT NULL,
    "idLogement" INTEGER NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "Favori_pkey" PRIMARY KEY ("id")
);

-- CreateIndex
CREATE UNIQUE INDEX "Favori_unique" ON "Favori"("idVoyageur", "idLogement");

-- AddForeignKey
ALTER TABLE "Favori" ADD CONSTRAINT "Favori_idVoyageur_fkey" FOREIGN KEY ("idVoyageur") REFERENCES "User"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Favori" ADD CONSTRAINT "Favori_idLogement_fkey" FOREIGN KEY ("idLogement") REFERENCES "Logement"("id") ON DELETE CASCADE ON UPDATE CASCADE;