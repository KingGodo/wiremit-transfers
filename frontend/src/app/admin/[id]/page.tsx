import { Suspense } from "react";

import { AdminTransfer } from "@/components/admin-transfer";

type AdminTransferRouteProps = {
  params: Promise<{ id: string }>;
};

async function AdminTransferContent({ params }: AdminTransferRouteProps) {
  const { id } = await params;
  return <AdminTransfer id={id} />;
}

export default function AdminTransferPage({ params }: AdminTransferRouteProps) {
  return (
    <Suspense
      fallback={
        <div className="mx-auto flex h-dvh max-h-dvh w-full max-w-6xl flex-col px-4 py-4 sm:px-6">
          <p className="text-sm text-[#4d6570]">Loading transfer</p>
        </div>
      }
    >
      <AdminTransferContent params={params} />
    </Suspense>
  );
}
