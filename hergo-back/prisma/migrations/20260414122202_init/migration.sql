/*
  Warnings:

  - You are about to drop the `Favori` table. If the table is not empty, all the data it contains will be lost.

*/
-- DropForeignKey
ALTER TABLE "Favori" DROP CONSTRAINT "Favori_idLogement_fkey";

-- DropForeignKey
ALTER TABLE "Favori" DROP CONSTRAINT "Favori_idVoyageur_fkey";

-- DropTable
DROP TABLE "Favori";
