-- CreateEnum
CREATE TYPE "PaymentStatus" AS ENUM ('EN_ATTENTE', 'CONFIRME', 'ECHOUE', 'REMBOURSE');

-- DropForeignKey
ALTER TABLE "Equipement" DROP CONSTRAINT "Equipement_idLogement_fkey";

-- DropForeignKey
ALTER TABLE "Espace" DROP CONSTRAINT "Espace_idLogement_fkey";

-- DropForeignKey
ALTER TABLE "Image" DROP CONSTRAINT "Image_idLogement_fkey";

-- CreateTable
CREATE TABLE "Payment" (
    "id" SERIAL NOT NULL,
    "idReservation" INTEGER NOT NULL,
    "stripePaymentId" TEXT,
    "amount" DOUBLE PRECISION NOT NULL,
    "currency" TEXT NOT NULL DEFAULT 'eur',
    "status" "PaymentStatus" NOT NULL DEFAULT 'EN_ATTENTE',
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updatedAt" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "Payment_pkey" PRIMARY KEY ("id")
);

-- AddForeignKey
ALTER TABLE "Image" ADD CONSTRAINT "Image_idLogement_fkey" FOREIGN KEY ("idLogement") REFERENCES "Logement"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Equipement" ADD CONSTRAINT "Equipement_idLogement_fkey" FOREIGN KEY ("idLogement") REFERENCES "Logement"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Espace" ADD CONSTRAINT "Espace_idLogement_fkey" FOREIGN KEY ("idLogement") REFERENCES "Logement"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "Payment" ADD CONSTRAINT "Payment_idReservation_fkey" FOREIGN KEY ("idReservation") REFERENCES "Reservation"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
