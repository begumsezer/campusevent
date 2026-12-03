
export interface Event {
  id: number;
  title: string;
  description: string;
  category?: string;
  location?: string;
  startDate: string;
  endDate: string;
  registrationDeadline: string;
  registrationOpensAt?: string;
  capacity: number;
  registeredCount: number;
  remainingSeats?: number;
  status: 'DRAFT' | 'PUBLISHED' | 'CANCELLED';
}
